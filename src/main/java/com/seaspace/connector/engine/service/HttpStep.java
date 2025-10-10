package com.seaspace.connector.engine.service;

import com.seaspace.connector.engine.model.Operation;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.Objects;

@Service
public class HttpStep {
    private final WebClient client;

    public HttpStep(WebClient client) {
        this.client = client;
    }

    public Mono<String> call(Operation op, String baseUrl, String token, Map
            <String,
                    String> queryContext, Map<String, Object> context) {
        String url = buildUrl(baseUrl, op, Objects.requireNonNullElseGet(context, () -> Map.of("input", queryContext)));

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
            return request
                    .body(BodyInserters.fromValue(op.getRequest().getBody()))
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

    @SuppressWarnings("unchecked")
    private String resolveTemplates(String text, Map<String, Object> context) {
        if (context == null) return text;

        for (Map.Entry<String, Object> entry : context.entrySet()) {
            String key = entry.getKey();
            Object val = entry.getValue();
            if (val instanceof Map<?, ?> nested) {
                for (Map.Entry<?, ?> inner : nested.entrySet()) {
                    String placeholder = "{{ " + key + "." + inner.getKey() + " }}";
                    text = text.replace(placeholder, inner.getValue().toString());
                }
            }
        }
        return text;
    }
}