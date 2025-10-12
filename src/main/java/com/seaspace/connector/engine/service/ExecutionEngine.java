package com.seaspace.connector.engine.service;

import com.seaspace.connector.engine.model.ConnectorConfig;
import com.seaspace.connector.engine.model.Operation;
import com.seaspace.connector.engine.model.ResponseMapping;
import com.seaspace.connector.engine.util.JsonPathUtil;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Service
public class ExecutionEngine {
    private final WebClient webClient;

    public ExecutionEngine(WebClient webClient) {
        this.webClient = webClient;
    }

    public Mono<Object> execute(
            ConnectorConfig config, String opId, Map<String, String> queryParams, Map<String, Object> body) {
        Operation op = config.findOperation(opId);
        ResponseMapping responseMapping = op.getResponse();

        Map<String, Object> baseContext = buildTemplateContext(queryParams, body);

        return new AuthStep(webClient).authenticate(config, baseContext).flatMap(authResult -> {
            Map<String, Object> operationContext = new java.util.LinkedHashMap<>(baseContext);
            if (authResult.context() != null && !authResult.context().isEmpty()) {
                operationContext.put("auth", authResult.context());
            }

            return new HttpStep(webClient)
                    .call(op, config.getRuntime().getBaseUrl(), authResult.token(), operationContext)
                    .map(resp -> buildResponsePayload(resp, responseMapping));
        });
    }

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
}
