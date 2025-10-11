package com.seaspace.connector.application.controller;

import com.seaspace.connector.engine.model.ConnectorConfig;
import com.seaspace.connector.engine.service.ConnectorRegistry;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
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

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Mono<String> updateConnector(@PathVariable String id, @RequestBody ConnectorConfig config) {
        if (config.getId() == null) {
            // If body is missing id, set it from path for convenience
            config.setId(id);
        }
        if (!id.equals(config.getId())) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Path id and body id must match"));
        }
        if (!registry.contains(id)) {
            return Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Connector not found: " + id));
        }
        
        try {
            registry.register(config);
            return Mono.just("Connector " + id + " updated");
        } catch (IllegalStateException e) {
            return Mono.error(new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage()));
        }
    }

    @DeleteMapping(path = "/{id}")
    public Mono<String> deleteConnector(@PathVariable String id) {
        boolean removed = registry.remove(id);
        if (!removed) {
            return Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Connector not found: " + id));
        }
        return Mono.just("Connector " + id + " deleted");
    }
}
