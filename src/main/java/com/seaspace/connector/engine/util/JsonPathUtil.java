package com.seaspace.connector.engine.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import com.jayway.jsonpath.spi.json.JsonProvider;
import reactor.core.publisher.Flux;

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
                        Map.Entry::getValue
                ));
    }

    private static Map<String, Object> convertObject(Object obj) {
        if (obj instanceof Map<?, ?> map) {
            return convertMap(map);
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
}