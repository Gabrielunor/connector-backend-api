package com.seaspace.connector.engine.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.seaspace.connector.engine.model.AuthConfig;
import com.seaspace.connector.engine.model.ConnectorConfig;
import com.seaspace.connector.engine.model.HeaderItem;
import com.seaspace.connector.engine.model.RequestConfig;
import com.seaspace.connector.engine.util.TemplateUtil;
import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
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
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class AuthStep {
    private static final Logger log = LoggerFactory.getLogger(AuthStep.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final WebClient client;

    public AuthStep(WebClient client) {
        this.client = client;
    }

    public Mono<AuthResult> authenticate(ConnectorConfig config, Map<String, Object> context) {
        AuthConfig auth = config.getAuth();
        if (auth == null
                || auth.getType() == null
                || auth.getType().isBlank()
                || "none".equalsIgnoreCase(auth.getType())
                || auth.getRequest() == null) {
            return Mono.just(AuthResult.empty());
        }

        RequestConfig request = auth.getRequest();
        HttpMethod method = resolveMethod(request);
        String url = buildUrl(config.getRuntime().getBaseUrl(), request, context);
        Map<String, String> headers = resolveHeaders(request.getHeaders(), context);
        Object resolvedBody = resolveBody(request, context);

        logRequest(method, url, headers, resolvedBody);

        WebClient.RequestBodySpec requestSpec = client.method(method)
                .uri(url)
                .headers(httpHeaders -> headers.forEach(httpHeaders::add));

        Mono<String> responseMono;
        if (resolvedBody != null) {
            responseMono = execute(requestSpec.body(BodyInserters.fromValue(resolvedBody)), method, url);
        } else {
            responseMono = execute(requestSpec, method, url);
        }

        return responseMono.flatMap(resp -> buildResult(resp, auth, request, context));
    }

    private Mono<AuthResult> buildResult(String resp,
                                         AuthConfig auth,
                                         RequestConfig request,
                                         Map<String, Object> context) {
        try {
            String token = extractToken(resp, auth);
            Map<String, Object> authContext = buildAuthContext(request, context, resp, auth, token);
            return Mono.just(new AuthResult(token, authContext));
        } catch (PathNotFoundException e) {
            return Mono.error(new IllegalStateException("Caminho do token inválido: " + auth.getResponse().getToken()));
        } catch (Exception e) {
            return Mono.error(e);
        }
    }

    private String extractToken(String resp, AuthConfig auth) {
        try {
            if (auth.getResponse() != null && auth.getResponse().getToken() != null) {
                String token = JsonPath.read(resp, auth.getResponse().getToken());
                return token;
            }

            Object doc = Configuration.defaultConfiguration().jsonProvider().parse(resp);
            if (doc instanceof Map<?, ?> map) {
                String token = findTokenField(map);
                if (token != null) return token;
            }

            throw new IllegalStateException("Token não encontrado na resposta de autenticação.");
        } catch (PathNotFoundException e) {
            throw e;
        }
    }

    @SuppressWarnings("unchecked")
    private String findTokenField(Map<?, ?> map) {
        List<String> candidates = List.of(
                "access_token", "accessToken", "token", "jwt", "bearer", "authToken"
        );

        for (Map.Entry<?, ?> entry : map.entrySet()) {
            String key = entry.getKey().toString();
            Object val = entry.getValue();

            if (candidates.contains(key) && val instanceof String s) {
                return s;
            }

            if (val instanceof Map<?, ?> nested) {
                String inner = findTokenField(nested);
                if (inner != null) return inner;
            }
        }
        return null;
    }

    private HttpMethod resolveMethod(RequestConfig request) {
        return Objects.requireNonNullElse(request.getMethod(), HttpMethod.POST);
    }

    private Object resolveBody(RequestConfig request, Map<String, Object> context) {
        if (request.getBody() == null || request.getBody().isEmpty()) {
            return null;
        }
        return TemplateUtil.applyTemplates(request.getBody(), context);
    }

    private Map<String, String> resolveHeaders(List<HeaderItem> headers, Map<String, Object> context) {
        Map<String, String> resolved = new LinkedHashMap<>();
        if (headers == null) {
            return resolved;
        }
        headers.forEach(hd -> resolved.put(hd.getName(), TemplateUtil.resolveTemplates(hd.getValue(), context)));
        return resolved;
    }

    private String buildUrl(String baseUrl, RequestConfig request, Map<String, Object> context) {
        StringBuilder sb = new StringBuilder(baseUrl + TemplateUtil.resolveTemplates(request.getUrl(), context));
        if (request.getQuery() != null && !request.getQuery().isEmpty()) {
            sb.append("?");
            request.getQuery().forEach((key, val) -> {
                Object resolved = TemplateUtil.applyTemplates(val, context);
                sb.append(key).append("=").append(resolved);
                sb.append("&");
            });
            sb.deleteCharAt(sb.length() - 1);
        }
        return sb.toString();
    }

    private Map<String, Object> buildAuthContext(RequestConfig request,
                                                 Map<String, Object> context,
                                                 String responseBody,
                                                 AuthConfig auth,
                                                 String token) throws JsonProcessingException {
        Map<String, Object> authContext = new LinkedHashMap<>();
        Map<String, Object> requestContext = new LinkedHashMap<>();
        requestContext.put("method", resolveMethod(request).name());
        requestContext.put("url", TemplateUtil.resolveTemplates(request.getUrl(), context));

        if (request.getHeaders() != null && !request.getHeaders().isEmpty()) {
            List<Map<String, String>> resolvedHeaders = request.getHeaders().stream()
                    .map(header -> Map.of(
                            "name", header.getName(),
                            "value", TemplateUtil.resolveTemplates(header.getValue(), context)))
                    .collect(Collectors.toList());
            requestContext.put("headers", resolvedHeaders);
        }

        if (request.getBody() != null && !request.getBody().isEmpty()) {
            requestContext.put("body", TemplateUtil.applyTemplates(request.getBody(), context));
        }

        if (request.getQuery() != null && !request.getQuery().isEmpty()) {
            Map<String, Object> resolvedQuery = new LinkedHashMap<>();
            request.getQuery().forEach((key, val) -> resolvedQuery.put(key, TemplateUtil.applyTemplates(val, context)));
            requestContext.put("query", resolvedQuery);
        }

        authContext.put("request", requestContext);

        Object parsedResponse = parseResponse(responseBody);
        if (parsedResponse != null) {
            authContext.put("response", parsedResponse);
        }

        if (token != null && !token.isBlank()) {
            authContext.put("token", token);
        }

        return authContext;
    }

    private Object parseResponse(String responseBody) throws JsonProcessingException {
        if (responseBody == null || responseBody.isBlank()) {
            return null;
        }
        return MAPPER.readValue(responseBody, Object.class);
    }
    private Mono<String> execute(WebClient.RequestHeadersSpec<?> spec, HttpMethod method, String url) {
        return spec.exchangeToMono(response -> {
            log.info("[AuthStep] {} {} -> {}", method, url, response.statusCode());
            if (response.statusCode().isError()) {
                return response.createException().flatMap(Mono::error);
            }
            return response.bodyToMono(String.class);
        });
    }

    private void logRequest(HttpMethod method, String url, Map<String, String> headers, Object body) {
        log.info("[AuthStep] {} {}", method, url);
        if (!headers.isEmpty()) {
            log.info("[AuthStep] headers={}", headers);
        }
        if (body != null) {
            log.info("[AuthStep] body={}", body);
        }
    }
}