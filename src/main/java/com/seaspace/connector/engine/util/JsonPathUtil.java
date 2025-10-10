package com.seaspace.connector.engine.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import com.jayway.jsonpath.spi.json.JsonProvider;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class JsonPathUtil {
    private static final ObjectMapper mapper = new ObjectMapper();
    private static final Configuration configuration = Configuration.defaultConfiguration();
    private static final JsonProvider provider = configuration.jsonProvider();

    public static Flux<Map<String, Object>> extractAsFlux(String json, String extractPath) {
        try {
            Object document = provider.parse(json);
            return Flux.fromIterable(resolveItems(document, extractPath))
                    .map(JsonPathUtil::convertExtractedObject);
        } catch (Exception e) {
            return Flux.error(e);
        }
    }

    public static Flux<Map<String, Object>> extractAndMap(String json, String extractPath, Map<String, Object> mapping) {
        if (mapping == null || mapping.isEmpty()) {
            return extractAsFlux(json, extractPath);
        }

        try {
            Object document = provider.parse(json);
            return Flux.fromIterable(resolveItems(document, extractPath))
                    .map(item -> applyMapping(item, mapping));
        } catch (Exception e) {
            return Flux.error(e);
        }
    }

    private static List<Object> resolveItems(Object document, String extractPath) {
        if (extractPath != null && !extractPath.isBlank()) {
            try {
                Object extracted = JsonPath.read(document, extractPath);
                return toItemList(extracted);
            } catch (PathNotFoundException e) {
                // mantém comportamento padrão retornando documento completo
            }
        }

        return toItemList(document);
    }

    private static List<Object> toItemList(Object value) {
        if (value == null) {
            return Collections.singletonList(null);
        }

        if (value instanceof List<?> list) {
            return new ArrayList<>(list);
        }

        return Collections.singletonList(value);
    }

    private static Map<String, Object> convertExtractedObject(Object obj) {
        if (obj == null) {
            return singleValueMap(null);
        }
        if (obj instanceof Map<?, ?> map) {
            return convertMap(map);
        }
        if (obj instanceof List<?> list) {
            return singleValueMap(list.stream().map(JsonPathUtil::convertValue).toList());
        }
        if (obj instanceof String s && s.trim().startsWith("{")) {
            try {
                return mapper.readValue(s, new TypeReference<>() {});
            } catch (Exception e) {
                return singleValueMap(s);
            }
        }
        return singleValueMap(obj);
    }

    private static Map<String, Object> convertMap(Map<?, ?> map) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            String key = entry.getKey() != null ? entry.getKey().toString() : null;
            result.put(key, convertValue(entry.getValue()));
        }
        return result;
    }

    private static Object convertValue(Object value) {
        if (value instanceof Map<?, ?> map) {
            return convertMap(map);
        }
        if (value instanceof List<?> list) {
            return list.stream().map(JsonPathUtil::convertValue).toList();
        }
        if (value instanceof String s) {
            String trimmed = s.trim();
            if (trimmed.startsWith("{")) {
                try {
                    return mapper.readValue(trimmed, new TypeReference<Map<String, Object>>() {});
                } catch (Exception ignored) {
                    return s;
                }
            }
            if (trimmed.startsWith("[")) {
                try {
                    return mapper.readValue(trimmed, new TypeReference<List<Object>>() {});
                } catch (Exception ignored) {
                    return s;
                }
            }
        }
        return value;
    }

    private static Map<String, Object> singleValueMap(Object value) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("value", value);
        return map;
    }

    private static Map<String, Object> applyMapping(Object item, Map<String, Object> mapping) {
        try {
            DocumentContext context = toDocumentContext(item);
            Map<String, Object> result = new LinkedHashMap<>();

            for (Map.Entry<String, Object> entry : mapping.entrySet()) {
                String targetField = entry.getKey();
                Object expressionObj = entry.getValue();

                if (expressionObj instanceof String expression && !expression.isBlank()) {
                    Object value;
                    try {
                        value = context.read(expression);
                    } catch (PathNotFoundException e) {
                        value = null;
                    }
                    result.put(targetField, convertValue(value));
                } else {
                    result.put(targetField, expressionObj);
                }
            }

            return result;
        } catch (Exception e) {
            throw new RuntimeException("Failed to apply response mapping", e);
        }
    }

    private static DocumentContext toDocumentContext(Object item) throws Exception {
        if (item == null) {
            return JsonPath.using(configuration).parse("null");
        }

        if (item instanceof String s) {
            String trimmed = s.trim();
            if (!trimmed.isEmpty() && (trimmed.startsWith("{") || trimmed.startsWith("["))) {
                return JsonPath.using(configuration).parse(trimmed);
            }
            return JsonPath.using(configuration).parse(mapper.writeValueAsString(s));
        }

        return JsonPath.using(configuration).parse(mapper.writeValueAsString(item));
    }
}
