package com.seaspace.connector.adapter.inbound.rest;

import com.seaspace.connector.application.service.ConnectorCommandService;
import com.seaspace.connector.application.service.ConnectorQueryService;
import com.seaspace.connector.domain.model.ConnectorConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/connectors")
@RequiredArgsConstructor
@Slf4j
public class ConnectorController {

    private final ConnectorCommandService commandService;
    private final ConnectorQueryService queryService;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public Mono<String> uploadConnector(@RequestBody ConnectorConfig config) {
        log.debug("Uploading connector {}", config.getId());
        commandService.register(config);
        return Mono.just("Connector " + config.getId() + " registered");
    }

    @GetMapping("/{id}")
    public Mono<ConnectorConfig> getConnector(@PathVariable String id) {
        return Mono.justOrEmpty(queryService.findActive(id));
    }

    /** Validates and updates an existing connector configuration. */
    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Mono<String> updateConnector(@PathVariable String id, @RequestBody ConnectorConfig config) {
        if (config.getId() == null) {
            config.setId(id);
        }
        if (!id.equals(config.getId())) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Path id and body id must match"));
        }
        if (!queryService.exists(id)) {
            return Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Connector not found: " + id));
        }

        try {
            commandService.update(config);
            return Mono.just("Connector " + id + " updated");
        } catch (IllegalStateException e) {
            return Mono.error(new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage()));
        }
    }

    @DeleteMapping(path = "/{id}")
    public Mono<String> deleteConnector(@PathVariable String id) {
        boolean removed = commandService.remove(id);
        if (!removed) {
            return Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Connector not found: " + id));
        }
        return Mono.just("Connector " + id + " deleted");
    }
}
