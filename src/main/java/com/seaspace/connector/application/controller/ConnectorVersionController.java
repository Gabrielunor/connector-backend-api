package com.seaspace.connector.application.controller;

import com.seaspace.connector.engine.model.ConnectorDocument;
import com.seaspace.connector.engine.service.PersistentConnectorRegistry;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/connectors")
@RequiredArgsConstructor
@ConditionalOnBean(PersistentConnectorRegistry.class)
public class ConnectorVersionController {
    
    private final PersistentConnectorRegistry persistentRegistry;
    
    @GetMapping("/{id}/versions")
    public Mono<List<ConnectorDocument>> getVersionHistory(@PathVariable String id) {
        return Mono.just(persistentRegistry.getVersionHistory(id));
    }
    
    @GetMapping("/{id}/document")
    public Mono<ConnectorDocument> getConnectorDocument(@PathVariable String id) {
        return Mono.justOrEmpty(persistentRegistry.getConnectorDocument(id));
    }
    
    @GetMapping
    public Mono<List<ConnectorDocument>> getAllConnectors() {
        return Mono.just(persistentRegistry.getAllActive()
                .stream()
                .map(config -> {
                    ConnectorDocument doc = new ConnectorDocument();
                    doc.setConfig(config);
                    return doc;
                })
                .toList());
    }
    
    @DeleteMapping("/{id}/hard")
    public Mono<String> hardDeleteConnector(@PathVariable String id) {
        boolean deleted = persistentRegistry.hardDelete(id);
        if (deleted) {
            return Mono.just("All versions of connector " + id + " permanently deleted");
        } else {
            return Mono.error(new RuntimeException("Connector not found: " + id));
        }
    }
}