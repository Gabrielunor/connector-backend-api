package com.seaspace.connector.engine.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import com.jayway.jsonpath.spi.json.JsonProvider;
import reactor.core.publisher.Flux;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class JsonPathUtil {
    private static final ObjectMapper mapper = new ObjectMapper();
    private static final JsonProvider provider = Configuration.defaultConfiguration().jsonProvider();

    public static Flux<Map<String, Object>> extractAsFlux(String json, String extractPath) {
        try {
            Object document = provider.parse(json);

            if (extractPath != null && !extractPath.isBlank()) {
                try {
                    Object extracted = JsonPath.read(document, extractPath);
                    return normalize(extracted);
                } catch (PathNotFoundException e) {
                    // continua para modo automático
                }
            }

            if (document instanceof List<?> list) {
                // JSON é um array na raiz
                return Flux.fromIterable(convertList(list));
            } else if (document instanceof Map<?, ?> map) {
                // JSON é um objeto
                return Flux.just(convertMap(map));
            } else if (document instanceof String s && s.trim().startsWith("{")) {
                // JSON é string JSON aninhada
                Map<String, Object> inner = mapper.readValue(s, new TypeReference<>() {});
                return Flux.just(inner);
            } else {
                // Valor primitivo
                return Flux.just(Map.of("value", document));
            }

        } catch (Exception e) {
            return Flux.error(e);
        }
    }

    private static Flux<Map<String, Object>> normalize(Object extracted) {
        if (extracted instanceof List<?> list) {
            return Flux.fromIterable(convertList(list));
        }
        if (extracted instanceof Map<?, ?> map) {
            return Flux.just(convertMap(map));
        }
        if (extracted instanceof String s && s.trim().startsWith("{")) {
            try {
                Map<String, Object> inner = mapper.readValue(s, new TypeReference<>() {});
                return Flux.just(inner);
            } catch (Exception e) {
                return Flux.just(Map.of("value", s));
            }
        }
        return Flux.just(Map.of("value", extracted));
    }

    private static List<Map<String, Object>> convertList(List<?> list) {
        return list.stream()
                .map(JsonPathUtil::convertObject)
                .toList();
    }

    private static Map<String, Object> convertMap(Map<?, ?> map) {
        return map.entrySet().stream()
                .collect(java.util.stream.Collectors.toMap(
                        e -> e.getKey().toString(),
                        e -> convertValue(e.getValue())
                ));
    }

    private static Map<String, Object> convertObject(Object obj) {
        if (obj instanceof Map<?, ?> map) {
            return convertMap(map);
        }
        if (obj instanceof List<?> list) {
            return Map.of("value", list.stream().map(JsonPathUtil::convertValue).toList());
        }
        if (obj instanceof String s && s.trim().startsWith("{")) {
            try {
                return mapper.readValue(s, new TypeReference<>() {});
            } catch (Exception e) {
                return Map.of("value", s);
            }
        }
        return Map.of("value", obj);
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

    public static Map<String, Object> applyMapping(Map<String, Object> item, Map<String, Object> mapping) {
        if (mapping == null || mapping.isEmpty()) {
            return item;
        }

        try {
            Object document = provider.parse(mapper.writeValueAsString(item));
            Map<String, Object> result = new LinkedHashMap<>();

            for (Map.Entry<String, Object> entry : mapping.entrySet()) {
                String targetField = entry.getKey();
                Object expressionObj = entry.getValue();

                if (expressionObj instanceof String expression && !expression.isBlank()) {
                    Object value;
                    try {
                        value = JsonPath.read(document, expression);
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
}