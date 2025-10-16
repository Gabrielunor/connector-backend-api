package com.seaspace.connector.infrastructure.persistence.adapter;

import com.seaspace.connector.domain.model.ConnectorConfig;
import com.seaspace.connector.domain.model.ConnectorVersion;
import com.seaspace.connector.domain.port.outbound.ConnectorRepositoryPort;
import com.seaspace.connector.infrastructure.persistence.document.ConnectorDocument;
import com.seaspace.connector.infrastructure.persistence.repository.MongoConnectorRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class MongoConnectorPersistenceAdapter implements ConnectorRepositoryPort {

    private final MongoConnectorRepository repository;

    /**
     * Persists the connector configuration creating a new version or updating the active one.
     */
    @Override
    public void save(ConnectorConfig config, String user, String changeDescription) {
        String connectorId = config.getId();
        log.info("Saving connector={} by user={} with reason={}", connectorId, user, changeDescription);

        Optional<ConnectorDocument> existing = repository.findByConnectorIdAndActiveTrue(connectorId);

        existing.ifPresentOrElse(document -> updateDocument(document, config, user, changeDescription),
                () -> createDocument(config, user, changeDescription));
    }

    @Override
    public ConnectorConfig findActive(String connectorId) {
        return repository
                .findByConnectorIdAndActiveTrue(connectorId)
                .map(ConnectorDocument::getConfig)
                .orElse(null);
    }

    @Override
    public boolean exists(String connectorId) {
        return repository.existsByConnectorIdAndActiveTrue(connectorId);
    }

    @Override
    public boolean deactivate(String connectorId, String user, String changeDescription) {
        log.info("Deactivating connector={} by user={} with reason={}", connectorId, user, changeDescription);
        Optional<ConnectorDocument> document = repository.findByConnectorIdAndActiveTrue(connectorId);
        if (document.isEmpty()) {
            return false;
        }

        ConnectorDocument doc = document.get();
        doc.setActive(false);
        doc.setUpdatedAt(LocalDateTime.now());
        doc.setUpdatedBy(user);
        doc.setChangeDescription(changeDescription);
        repository.save(doc);
        return true;
    }

    @Override
    public List<ConnectorConfig> findAllActive() {
        return repository.findByActiveTrue().stream().map(ConnectorDocument::getConfig).toList();
    }

    @Override
    public List<ConnectorVersion> findHistory(String connectorId) {
        return repository.findByConnectorIdOrderByVersionDesc(connectorId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<ConnectorVersion> findActiveVersion(String connectorId) {
        return repository.findByConnectorIdAndActiveTrue(connectorId).map(this::toDomain);
    }

    @Override
    public Optional<ConnectorConfig> findVersionById(String documentId) {
        return repository.findById(documentId).map(ConnectorDocument::getConfig);
    }

    @Override
    public boolean hardDelete(String connectorId) {
        log.warn("Hard deleting connector={} (all versions)", connectorId);
        List<ConnectorDocument> allVersions = repository.findAllVersionsByConnectorId(connectorId);
        repository.deleteAll(allVersions);
        return !allVersions.isEmpty();
    }

    private void updateDocument(
            ConnectorDocument document, ConnectorConfig config, String user, String changeDescription) {
        if (!document.isActive()) {
            throw new IllegalStateException("Cannot update inactive connector: " + document.getConnectorId());
        }
        document.setConfig(config);
        document.setUpdatedBy(user);
        document.setUpdatedAt(LocalDateTime.now());
        document.setChangeDescription(changeDescription);
        repository.save(document);
        log.info("Updated connector={} to version={}", document.getConnectorId(), document.getVersion());
    }

    private void createDocument(ConnectorConfig config, String user, String changeDescription) {
        ConnectorDocument document = new ConnectorDocument();
        document.setConnectorId(config.getId());
        document.setConfig(config);
        document.setCreatedBy(user);
        document.setUpdatedBy(user);
        document.setChangeDescription(changeDescription);
        document.setActive(true);

        repository.save(document);
        log.info("Created connector={} version={}", document.getConnectorId(), document.getVersion());
    }

    private ConnectorVersion toDomain(ConnectorDocument document) {
        return new ConnectorVersion(
                document.getId(),
                document.getConnectorId(),
                document.getVersion(),
                document.getCreatedAt(),
                document.getUpdatedAt(),
                document.getCreatedBy(),
                document.getUpdatedBy(),
                document.isActive(),
                document.getChangeDescription(),
                document.getPreviousVersion(),
                document.getConfig());
    }
}
