package com.seaspace.connector.engine.service;

import com.seaspace.connector.engine.model.ConnectorConfig;
import com.seaspace.connector.engine.model.Operation;
import com.seaspace.connector.engine.model.ResponseMapping;
import com.seaspace.connector.engine.util.JsonPathUtil;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClient.Builder;
import reactor.core.publisher.Flux;
import java.util.Map;

@Service
public class ExecutionEngine {
    private final WebClient webClient;

    public ExecutionEngine(Builder builder) {
        this(builder.build());
    }

    ExecutionEngine(WebClient webClient) {
        this.webClient = webClient;
    }

    public Flux<Map<String, Object>> execute(ConnectorConfig config, String opId, Map
            <String,
                    String> queryParams, Map<String, Object> body) {
        Operation op = config.findOperation(opId);
        ResponseMapping responseMapping = op.getResponse();

        Map<String, Object> baseContext = buildTemplateContext(queryParams, body);

        return new AuthStep(webClient)
                .authenticate(config, baseContext)
                .flatMapMany(authResult -> {
                    Map<String, Object> operationContext = new java.util.LinkedHashMap<>(baseContext);
                    if (authResult.context() != null && !authResult.context().isEmpty()) {
                        operationContext.put("auth", authResult.context());
                    }

                    return new HttpStep(webClient)
                            .call(op, config.getRuntime().getBaseUrl(), authResult.token(), operationContext)
                                .flatMapMany(resp -> {
                                    String extractPath = responseMapping != null ? responseMapping.getExtract() : null;

                                    if (responseMapping != null && responseMapping.getMap() != null && !responseMapping.getMap().isEmpty()) {
                                        return JsonPathUtil.extractAndMap(resp, extractPath, responseMapping.getMap());
                                    }

                                    return JsonPathUtil.extractAsFlux(resp, extractPath);
                                });
                });
    }

    private Map<String, Object> buildTemplateContext(Map<String, String> queryParams,
                                                     Map<String, Object> body) {
        Map<String, Object> context = new java.util.LinkedHashMap<>();
        context.put("input", queryParams != null ? queryParams : Map.of());

        if (body != null) {
            context.putAll(body);
        }

        return context;
    }
}

