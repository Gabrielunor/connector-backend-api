package com.seaspace.connector.application.controller;

import com.seaspace.connector.engine.model.ConnectorConfig;
import com.seaspace.connector.engine.service.ConnectorRegistry;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/connectors")
public class ConnectorController {
    private final ConnectorRegistry registry;

    public ConnectorController(ConnectorRegistry registry) {
        this.registry = registry;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public Mono<String> uploadConnector(@RequestBody ConnectorConfig config) {
        registry.register(config);
        return Mono.just("Connector " + config.getId() + " registered");
    }

    @GetMapping("/{id}")
    public Mono<ConnectorConfig> getConnector(@PathVariable String id) {
        return Mono.justOrEmpty(registry.get(id));
    }
}
