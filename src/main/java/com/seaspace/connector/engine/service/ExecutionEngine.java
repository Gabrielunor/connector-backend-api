package com.seaspace.connector.engine.service;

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
    private final WebClient webClient = WebClient.create();

    public Flux<Map<String, Object>> execute(ConnectorConfig config, String opId, Map
            <String,
                    String> queryParams, Map<String, Object> body) {
        Operation op = config.findOperation(opId);
        ResponseMapping responseMapping = op.getResponse();

        return new AuthStep(webClient)
                .authenticate(config)
                .flatMapMany(token ->
                        new HttpStep(webClient)
                                .call(op, config.getRuntime().getBaseUrl(), token, queryParams, body)
                                .flatMapMany(resp -> {
                                    Flux<Map<String, Object>> extracted = JsonPathUtil.extractAsFlux(
                                            resp,
                                            responseMapping != null ? responseMapping.getExtract() : null
                                    );

                                    if (responseMapping != null && responseMapping.getMap() != null && !responseMapping.getMap().isEmpty()) {
                                        return extracted.map(item -> JsonPathUtil.applyMapping(item, responseMapping.getMap()));
                                    }

                                    return extracted;
                                })
                );
    }
}

