package com.seaspace.connector.application.service;

import com.seaspace.connector.domain.model.AuthResult;
import com.seaspace.connector.domain.model.ConnectorConfig;
import com.seaspace.connector.domain.model.Operation;
import com.seaspace.connector.domain.model.ResponseMapping;
import com.seaspace.connector.domain.port.outbound.AuthenticationPort;
import com.seaspace.connector.domain.port.outbound.OperationExecutionPort;
import com.seaspace.connector.domain.support.JsonPathUtil;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConnectorExecutionService {

    private final AuthenticationPort authenticationPort;
    private final OperationExecutionPort operationExecutionPort;

    /**
     * Executes a connector operation by orchestrating the authentication and HTTP execution steps.
     * The method builds a unified context with the request data and maps the response when needed.
     */
    public Mono<Object> execute(
            ConnectorConfig config, String opId, Map<String, String> queryParams, Map<String, Object> body) {
        log.debug("Preparing execution for connector={} operation={} queryParams={} bodyKeys={}",
                config.getId(),
                opId,
                queryParams,
                body != null ? body.keySet() : List.of());

        Operation operation = config.findOperation(opId);
        if (operation == null) {
            log.warn("Operation {} not found for connector {}", opId, config.getId());
            return Mono.error(new IllegalArgumentException("Operation not found: " + opId));
        }

        ResponseMapping responseMapping = operation.getResponse();
        Map<String, Object> baseContext = buildTemplateContext(queryParams, body);

        return authenticationPort
                .authenticate(config, baseContext)
                .defaultIfEmpty(AuthResult.empty())
                .flatMap(authResult -> {
                    Map<String, Object> operationContext = enrichWithAuth(baseContext, authResult);
                    log.debug("Executing operation {} for connector {} with context keys={}", opId, config.getId(),
                            operationContext.keySet());
                    return operationExecutionPort
                            .execute(operation, config.getRuntime().getBaseUrl(), authResult.token(), operationContext)
                            .map(responseBody -> buildResponsePayload(responseBody, responseMapping));
                });
    }

    private Map<String, Object> enrichWithAuth(Map<String, Object> baseContext, AuthResult authResult) {
        Map<String, Object> enrichedContext = new LinkedHashMap<>(baseContext);
        if (authResult.context() != null && !authResult.context().isEmpty()) {
            enrichedContext.put("auth", authResult.context());
        }
        return enrichedContext;
    }

    /** Builds the template context combining query parameters and request body. */
    private Map<String, Object> buildTemplateContext(Map<String, String> queryParams, Map<String, Object> body) {
        Map<String, Object> context = new LinkedHashMap<>();
        Map<String, Object> inputContext = new LinkedHashMap<>();

        if (queryParams != null && !queryParams.isEmpty()) {
            queryParams.forEach(inputContext::put);
        }

        if (body != null && !body.isEmpty()) {
            mergeIntoInput(inputContext, body);
            context.putAll(body);
        }

        context.put("input", inputContext);
        return context;
    }

    private void mergeIntoInput(Map<String, Object> inputContext, Map<String, Object> body) {
        body.forEach((key, value) -> inputContext.put(key, cloneValue(value)));
    }

    private Object cloneValue(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> copy = new LinkedHashMap<>();
            map.forEach((k, v) -> copy.put(k.toString(), cloneValue(v)));
            return copy;
        }

        if (value instanceof List<?> list) {
            return list.stream().map(this::cloneValue).toList();
        }

        return value;
    }

    /** Maps the raw response payload according to the connector response mapping rules. */
    private Object buildResponsePayload(String responseBody, ResponseMapping responseMapping) {
        String extractPath = responseMapping != null ? responseMapping.getExtract() : null;

        JsonPathUtil.Extraction extraction = (responseMapping != null
                        && responseMapping.getMap() != null
                        && !responseMapping.getMap().isEmpty())
                ? JsonPathUtil.extractAndMap(responseBody, extractPath, responseMapping.getMap())
                : JsonPathUtil.extract(responseBody, extractPath);

        List<Object> items = extraction.items();
        if (items == null || items.isEmpty()) {
            return extraction.fromArray() ? List.of() : null;
        }

        if (extraction.fromArray()) {
            return items;
        }

        if (items.size() == 1) {
            return items.get(0);
        }

        return items;
    }
}
