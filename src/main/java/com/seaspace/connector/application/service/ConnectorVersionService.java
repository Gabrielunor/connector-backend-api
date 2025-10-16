package com.seaspace.connector.application.service;

import com.seaspace.connector.domain.model.ConnectorConfig;
import com.seaspace.connector.domain.model.ConnectorVersion;
import com.seaspace.connector.domain.port.outbound.ConnectorRepositoryPort;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConnectorVersionService {

    private final ConnectorRepositoryPort repositoryPort;

    public List<ConnectorVersion> history(String connectorId) {
        return repositoryPort.findHistory(connectorId);
    }

    public Optional<ConnectorVersion> activeDocument(String connectorId) {
        return repositoryPort.findActiveVersion(connectorId);
    }

    public Optional<ConnectorConfig> findVersion(String documentId) {
        return repositoryPort.findVersionById(documentId);
    }

    public boolean hardDelete(String connectorId) {
        boolean deleted = repositoryPort.hardDelete(connectorId);
        if (deleted) {
            log.warn("All versions for connector {} were permanently deleted", connectorId);
        } else {
            log.warn("No versions found for connector {} to delete", connectorId);
        }
        return deleted;
    }
}
