package com.seaspace.connector.adapter.inbound.rest;

import com.seaspace.connector.application.service.ConnectorQueryService;
import com.seaspace.connector.application.service.ConnectorVersionService;
import com.seaspace.connector.domain.model.ConnectorConfig;
import com.seaspace.connector.domain.model.ConnectorVersion;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/connectors")
@RequiredArgsConstructor
@Slf4j
public class ConnectorVersionController {

    private final ConnectorVersionService versionService;
    private final ConnectorQueryService queryService;

    @GetMapping("/{id}/versions")
    public Mono<List<ConnectorVersion>> getVersionHistory(@PathVariable String id) {
        return Mono.just(versionService.history(id));
    }

    @GetMapping("/{id}/document")
    public Mono<ConnectorVersion> getConnectorDocument(@PathVariable String id) {
        return Mono.justOrEmpty(versionService.activeDocument(id));
    }

    @GetMapping
    public Mono<List<ConnectorConfig>> getAllConnectors() {
        return Mono.just(queryService.findAllActive());
    }

    /** Permanently deletes all versions of a connector. */
    @DeleteMapping("/{id}/hard")
    public Mono<String> hardDeleteConnector(@PathVariable String id) {
        boolean deleted = versionService.hardDelete(id);
        if (deleted) {
            return Mono.just("All versions of connector " + id + " permanently deleted");
        }
        log.warn("Attempted hard delete for connector {} but no versions were found", id);
        return Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Connector not found: " + id));
    }
}
