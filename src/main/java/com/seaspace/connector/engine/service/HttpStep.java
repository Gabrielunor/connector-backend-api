package com.seaspace.connector.engine.service;

import com.seaspace.connector.engine.model.Operation;
import com.seaspace.connector.engine.util.TemplateUtil;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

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
                    if (op.getRequest().getHeaders() != null) {
                        op.getRequest().getHeaders()
                                .forEach(hd -> h.add(hd.getName(), TemplateUtil.resolveTemplates(hd.getValue(), context)));
                    }
                    if (token != null && !token.isEmpty()) {
                        h.add("Authorization", "Bearer " + token);
                    }
                });

        if (op.getRequest().getBody() != null && !op.getRequest().getBody().isEmpty()) {
            Object resolvedBody = TemplateUtil.applyTemplates(op.getRequest().getBody(), context);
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
                String resolvedVal = TemplateUtil.resolveTemplates(val.toString(), ctx);
                sb.append(key).append("=").append(resolvedVal).append("&");
            });
            sb.deleteCharAt(sb.length() - 1); // remove o último &
        }
        return sb.toString();
    }
}