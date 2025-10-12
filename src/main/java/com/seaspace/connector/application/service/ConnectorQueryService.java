package com.seaspace.connector.application.service;

import com.seaspace.connector.domain.model.ConnectorConfig;
import com.seaspace.connector.domain.port.outbound.ConnectorRepositoryPort;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConnectorQueryService {

    private final ConnectorRepositoryPort repositoryPort;

    public ConnectorConfig findActive(String connectorId) {
        ConnectorConfig config = repositoryPort.findActive(connectorId);
        if (config == null) {
            log.warn("Connector {} not found", connectorId);
        } else {
            log.debug("Connector {} retrieved", connectorId);
        }
        return config;
    }

    public boolean exists(String connectorId) {
        return repositoryPort.exists(connectorId);
    }

    public List<ConnectorConfig> findAllActive() {
        return repositoryPort.findAllActive();
    }
}
