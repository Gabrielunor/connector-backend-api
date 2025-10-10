package com.seaspace.connector.engine.service;

import com.seaspace.connector.engine.model.HeaderItem;
import com.seaspace.connector.engine.model.Operation;
import com.seaspace.connector.engine.model.RequestConfig;
import com.seaspace.connector.engine.util.TemplateUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class HttpStep {
    private static final Logger log = LoggerFactory.getLogger(HttpStep.class);

    private final WebClient client;

    public HttpStep(WebClient client) {
        this.client = client;
    }

    public Mono<String> call(Operation op,
                             String baseUrl,
                             String token,
                             Map<String, Object> context) {
        RequestConfig config = op.getRequest();
        HttpMethod method = resolveMethod(config);
        String url = buildUrl(baseUrl, config, context);

        Map<String, String> headers = resolveHeaders(config.getHeaders(), context);
        if (token != null && !token.isBlank() && !containsAuthorizationHeader(headers)) {
            headers.put("Authorization", "Bearer " + token);
        }

        Object resolvedBody = resolveBody(config, context);

        logRequest(method, url, headers, resolvedBody);

        WebClient.RequestBodySpec request = client.method(method)
                .uri(url)
                .headers(httpHeaders -> headers.forEach(httpHeaders::add));

        if (resolvedBody != null) {
            return execute(request.body(BodyInserters.fromValue(resolvedBody)), method, url);
        }

        return execute(request, method, url);
    }

    private Mono<String> execute(WebClient.RequestHeadersSpec<?> spec, HttpMethod method, String url) {
        return spec.exchangeToMono(response -> {
            log.info("[HttpStep] {} {} -> {}", method, url, response.statusCode());
            if (response.statusCode().isError()) {
                return response.createException().flatMap(Mono::error);
            }
            return response.bodyToMono(String.class);
        });
    }

    private HttpMethod resolveMethod(RequestConfig config) {
        return config.getMethod() != null ? config.getMethod() : HttpMethod.GET;
    }

    private Map<String, String> resolveHeaders(List<HeaderItem> headers, Map<String, Object> context) {
        Map<String, String> resolved = new LinkedHashMap<>();
        if (headers == null) {
            return resolved;
        }
        headers.forEach(header -> resolved.put(header.getName(), TemplateUtil.resolveTemplates(header.getValue(), context)));
        return resolved;
    }

    private boolean containsAuthorizationHeader(Map<String, String> headers) {
        return headers.keySet().stream().anyMatch(name -> "authorization".equalsIgnoreCase(name));
    }

    private Object resolveBody(RequestConfig config, Map<String, Object> context) {
        if (config.getBody() == null || config.getBody().isEmpty()) {
            return null;
        }
        return TemplateUtil.applyTemplates(config.getBody(), context);
    }

    private void logRequest(HttpMethod method, String url, Map<String, String> headers, Object body) {
        log.info("[HttpStep] {} {}", method, url);
        if (!headers.isEmpty()) {
            log.info("[HttpStep] headers={}", headers);
        }
        if (body != null) {
            log.info("[HttpStep] body={}", body);
        }
    }

    private String buildUrl(String baseUrl, RequestConfig config, Map<String, Object> ctx) {
        StringBuilder sb = new StringBuilder(baseUrl + TemplateUtil.resolveTemplates(config.getUrl(), ctx));
        if (config.getQuery() != null && !config.getQuery().isEmpty()) {
            sb.append("?");
            config.getQuery().forEach((key, val) -> {
                Object resolved = TemplateUtil.applyTemplates(val, ctx);
                sb.append(key).append("=").append(resolved).append("&");
            });
            sb.deleteCharAt(sb.length() - 1);
        }
        return sb.toString();
    }
}