package com.seaspace.connector.application.service;

import com.seaspace.connector.domain.model.ConnectorConfig;
import com.seaspace.connector.domain.port.outbound.ConnectorRepositoryPort;
import com.seaspace.connector.infrastructure.config.ConnectorProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConnectorCommandService {

    private final ConnectorRepositoryPort repositoryPort;
    private final ConnectorProperties properties;

    /** Registers a new connector configuration. */
    public void register(ConnectorConfig config) {
        repositoryPort.save(
                config,
                properties.getDefaults().getRegistrationUser(),
                properties.getDefaults().getRegistrationDescription());
        log.info("Connector {} registered", config.getId());
    }

    /** Updates an existing connector configuration. */
    public void update(ConnectorConfig config) {
        repositoryPort.save(
                config,
                properties.getDefaults().getRegistrationUser(),
                properties.getDefaults().getUpdateDescription());
        log.info("Connector {} updated", config.getId());
    }

    /** Performs a soft delete on the connector configuration. */
    public boolean remove(String connectorId) {
        boolean removed = repositoryPort.deactivate(
                connectorId,
                properties.getDefaults().getRegistrationUser(),
                properties.getDefaults().getDeletionDescription());
        if (removed) {
            log.info("Connector {} soft deleted", connectorId);
        } else {
            log.warn("Attempted to delete connector {} but it was not found", connectorId);
        }
        return removed;
    }
}
