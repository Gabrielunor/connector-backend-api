package com.seaspace.connector.engine.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.seaspace.connector.engine.model.AuthConfig;
import com.seaspace.connector.engine.model.ConnectorConfig;
import com.seaspace.connector.engine.model.Operation;
import com.seaspace.connector.engine.model.ResponseMapping;
import com.seaspace.connector.engine.util.JsonPathUtil;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import java.util.Map;

@Service
public class ExecutionEngine {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private final WebClient webClient = WebClient.create();

    public Flux<Map<String, Object>> execute(ConnectorConfig config, String opId, Map
            <String,
                    String> queryParams, Map<String, Object> body) {
        Operation op = config.findOperation(opId);
        ResponseMapping responseMapping = op.getResponse();

        Map<String, Object> templateContext = buildTemplateContext(config.getAuth(), queryParams, body);

        return new AuthStep(webClient)
                .authenticate(config)
                .flatMapMany(token ->
                        new HttpStep(webClient)
                                .call(op, config.getRuntime().getBaseUrl(), token, templateContext)
                                .flatMapMany(resp -> {
                                    String extractPath = responseMapping != null ? responseMapping.getExtract() : null;

                                    if (responseMapping != null && responseMapping.getMap() != null && !responseMapping.getMap().isEmpty()) {
                                        return JsonPathUtil.extractAndMap(resp, extractPath, responseMapping.getMap());
                                    }

                                    return JsonPathUtil.extractAsFlux(resp, extractPath);
                                })
                );
    }

    private Map<String, Object> buildTemplateContext(AuthConfig auth,
                                                     Map<String, String> queryParams,
                                                     Map<String, Object> body) {
        Map<String, Object> context = new java.util.LinkedHashMap<>();
        context.put("input", queryParams != null ? queryParams : Map.of());

        if (body != null) {
            context.putAll(body);
        }

        if (auth != null) {
            Map<String, Object> authMap = OBJECT_MAPPER.convertValue(auth, new TypeReference<>() {});
            context.put("auth", authMap);
        }

        return context;
    }
}

