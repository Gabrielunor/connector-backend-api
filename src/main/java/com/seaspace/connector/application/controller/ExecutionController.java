package com.seaspace.connector.application.controller;

import com.seaspace.connector.engine.model.ConnectorConfig;
import com.seaspace.connector.engine.service.ConnectorRegistry;
import com.seaspace.connector.engine.service.ExecutionEngine;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import java.util.Map;

@RestController
@RequestMapping("/execute")
public class ExecutionController {
    private final ConnectorRegistry registry;
    private final ExecutionEngine executor;

    public ExecutionController(ConnectorRegistry registry, ExecutionEngine executor) {
        this.registry = registry;
        this.executor = executor;
    }

    @GetMapping("/{connectorId}/{operationId}")
    public Flux<Map<String, Object>> executeGet(
            @PathVariable String connectorId,
            @PathVariable String operationId,
            @RequestParam Map<String, String> queryParams) {

        ConnectorConfig config = registry.get(connectorId);
        if (config == null) {
            return Flux.error(new RuntimeException("Connector not found: " + connectorId));
        }

        return executor.execute(config, operationId, queryParams, null);
    }

    @PostMapping("/{connectorId}/{operationId}")
    public Flux<Map<String, Object>> executePost(
            @PathVariable String connectorId,
            @PathVariable String operationId,
            @RequestParam Map<String, String> queryParams,
            @RequestBody Map<String, Object> body) {

        ConnectorConfig config = registry.get(connectorId);
        if (config == null) {
            return Flux.error(new RuntimeException("Connector not found: " + connectorId));
        }

        return executor.execute(config, operationId, queryParams, body);
    }
}

