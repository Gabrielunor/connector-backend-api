package com.seaspace.connector.infrastructure.webclient;

import com.seaspace.connector.domain.model.HeaderItem;
import com.seaspace.connector.domain.model.Operation;
import com.seaspace.connector.domain.model.RequestConfig;
import com.seaspace.connector.domain.port.outbound.OperationExecutionPort;
import com.seaspace.connector.domain.support.TemplateUtil;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
@Slf4j
public class WebClientOperationAdapter implements OperationExecutionPort {

    private final WebClient client;

    /** Executes the HTTP step of a connector operation. */
    @Override
    public Mono<String> execute(
            Operation operation, String baseUrl, String token, Map<String, Object> context) {
        RequestConfig request = operation.getRequest();
        HttpMethod method = resolveMethod(request);
        String url = buildUrl(baseUrl, request, context);

        Map<String, String> headers = resolveHeaders(request.getHeaders(), context);
        if (token != null && !token.isBlank() && !containsAuthorizationHeader(headers)) {
            headers.put("Authorization", "Bearer " + token);
        }

        Object resolvedBody = resolveBody(request, context);
        logRequest(operation.getId(), method, url, headers, resolvedBody);

        WebClient.RequestBodySpec requestSpec =
                client.method(method).uri(url).headers(httpHeaders -> headers.forEach(httpHeaders::add));

        return resolvedBody != null
                ? execute(requestSpec.body(BodyInserters.fromValue(resolvedBody)), method, url, operation.getId())
                : execute(requestSpec, method, url, operation.getId());
    }

    private Mono<String> execute(
            WebClient.RequestHeadersSpec<?> spec, HttpMethod method, String url, String operationId) {
        return spec.exchangeToMono(response -> {
            log.info("[Operation] id={} {} {} -> {}", operationId, method, url, response.statusCode());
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
        headers.forEach(
                header -> resolved.put(header.getName(), TemplateUtil.resolveTemplates(header.getValue(), context)));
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

    private void logRequest(
            String operationId, HttpMethod method, String url, Map<String, String> headers, Object body) {
        log.debug("[Operation] id={} {} {}", operationId, method, url);
        if (!headers.isEmpty()) {
            log.trace("[Operation] headers={}", headers);
        }
        if (body != null) {
            log.trace("[Operation] body={}", body);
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
