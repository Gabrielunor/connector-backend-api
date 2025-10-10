package com.seaspace.connector.engine.service;

import com.seaspace.connector.engine.model.Operation;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class HttpStep {
    private final WebClient client;

    public HttpStep(WebClient client) {
        this.client = client;
    }

    public Mono<String> call(Operation op,
                             String baseUrl,
                             String token,
                             Map<String, Object> context) {
        String url = buildUrl(baseUrl, op, context);

        WebClient.RequestBodySpec request = client.method(op.getRequest().getMethod())
                .uri(url)
                .headers(h -> {
                    // Headers opcionais
                    if (op.getRequest().getHeaders() != null) {
                        op.getRequest().getHeaders().forEach(hd -> h.add(hd.getName(), resolveTemplates(hd.getValue(), context)));
                    }
                    // Token opcional
                    if (token != null && !token.isEmpty()) {
                        h.add("Authorization", "Bearer " + token);
                    }
                });

        if (op.getRequest().getBody() != null && !op.getRequest().getBody().isEmpty()) {
            Object resolvedBody = applyTemplates(op.getRequest().getBody(), context);
            return request
                    .body(BodyInserters.fromValue(resolvedBody))
                    .retrieve()
                    .bodyToMono(String.class);
        } else {
            return request
                    .retrieve()
                    .bodyToMono(String.class);
        }
    }

    private String buildUrl(String baseUrl, Operation op, Map<String, Object> ctx) {
        StringBuilder sb = new StringBuilder(baseUrl + op.getRequest().getUrl());
        if (op.getRequest().getQuery() != null && !op.getRequest().getQuery().isEmpty()) {
            sb.append("?");
            op.getRequest().getQuery().forEach((key, val) -> {
                String resolvedVal = resolveTemplates(val.toString(), ctx);
                sb.append(key).append("=").append(resolvedVal).append("&");
            });
            sb.deleteCharAt(sb.length() - 1); // remove o último &
        }
        return sb.toString();
    }

    private Object applyTemplates(Object value, Map<String, Object> context) {
        if (value instanceof String str) {
            return resolveTemplates(str, context);
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> resolved = new LinkedHashMap<>();
            map.forEach((k, v) -> resolved.put(k.toString(), applyTemplates(v, context)));
            return resolved;
        }
        if (value instanceof List<?> list) {
            return list.stream().map(item -> applyTemplates(item, context)).toList();
        }
        return value;
    }

    private String resolveTemplates(String text, Map<String, Object> context) {
        if (context == null || context.isEmpty()) {
            return text;
        }

        String resolved = text;
        for (Map.Entry<String, Object> entry : context.entrySet()) {
            resolved = replaceRecursive(resolved, entry.getKey(), entry.getValue());
        }
        return resolved;
    }

    private String replaceRecursive(String text, String path, Object value) {
        if (value instanceof Map<?, ?> map) {
            String result = text;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String childPath = path + "." + entry.getKey();
                result = replaceRecursive(result, childPath, entry.getValue());
            }
            return result;
        }

        if (value instanceof List<?> list) {
            String result = text;
            for (int i = 0; i < list.size(); i++) {
                Object item = list.get(i);
                String childPath = path + "[" + i + "]";
                result = replaceRecursive(result, childPath, item);
            }
            return result;
        }

        if (value != null) {
            String placeholder = "{{ " + path + " }}";
            return text.replace(placeholder, value.toString());
        }
        return text;
    }
}