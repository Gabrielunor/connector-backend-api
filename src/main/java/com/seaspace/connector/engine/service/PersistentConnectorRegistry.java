package com.seaspace.connector.engine.service;

import com.seaspace.connector.engine.model.ConnectorConfig;
import com.seaspace.connector.engine.model.ConnectorDocument;
import com.seaspace.connector.engine.repository.MongoConnectorRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class PersistentConnectorRegistry implements ConnectorRegistry {
    
    private final MongoConnectorRepository repository;
    
    @Override
    public void register(ConnectorConfig config) {
        register(config, "system", "Connector registration");
    }
    
    public void register(ConnectorConfig config, String user, String changeDescription) {
        String connectorId = config.getId();
        log.info("Registering/Updating connector: {}", connectorId);

        // Find existing active connector
        Optional<ConnectorDocument> existing = repository.findByConnectorIdAndActiveTrue(connectorId);
        
        if (existing.isPresent()) {
            // Update existing document in-place
            ConnectorDocument document = existing.get();
            
            // Validate that connector is active
            if (!document.isActive()) {
                throw new IllegalStateException("Cannot update inactive connector: " + connectorId + ". Connector must be active to be updated.");
            }
            
            // Update fields (version will be incremented automatically by @Version)
            document.setConfig(config);
            document.setUpdatedBy(user);
            document.setUpdatedAt(LocalDateTime.now());
            document.setChangeDescription(changeDescription);
            
            repository.save(document);
            log.info("Updated connector: {} to version: {}", connectorId, document.getVersion());
        } else {
            // Create new connector (first time registration)
            ConnectorDocument document = new ConnectorDocument();
            document.setConnectorId(connectorId);
            document.setConfig(config);
            document.setCreatedBy(user);
            document.setUpdatedBy(user);
            document.setChangeDescription(changeDescription);
            document.setActive(true);
            
            repository.save(document);
            log.info("Created new connector: {} with version: {}", connectorId, document.getVersion());
        }
    }
    
    @Override
    public ConnectorConfig get(String connectorId) {
        log.debug("Retrieving connector: {}", connectorId);
        return repository.findByConnectorIdAndActiveTrue(connectorId)
                .map(ConnectorDocument::getConfig)
                .orElse(null);
    }
    
    @Override
    public boolean contains(String connectorId) {
        return repository.existsByConnectorIdAndActiveTrue(connectorId);
    }
    
    @Override
    public boolean remove(String connectorId) {
        log.info("Removing connector: {}", connectorId);
        Optional<ConnectorDocument> document = repository.findByConnectorIdAndActiveTrue(connectorId);
        if (document.isPresent()) {
            ConnectorDocument doc = document.get();
            doc.setActive(false);
            doc.setUpdatedAt(LocalDateTime.now());
            doc.setChangeDescription("Connector deleted");
            repository.save(doc);
            log.info("Soft deleted connector: {}", connectorId);
            return true;
        }
        return false;
    }
    
    public List<ConnectorConfig> getAllActive() {
        return repository.findByActiveTrue()
                .stream()
                .map(ConnectorDocument::getConfig)
                .collect(Collectors.toList());
    }
    
    public List<ConnectorDocument> getVersionHistory(String connectorId) {
        return repository.findByConnectorIdOrderByVersionDesc(connectorId);
    }
    
    public Optional<ConnectorDocument> getConnectorDocument(String connectorId) {
        return repository.findByConnectorIdAndActiveTrue(connectorId);
    }
    
    public Optional<ConnectorConfig> getVersion(String documentId) {
        return repository.findById(documentId)
                .map(ConnectorDocument::getConfig);
    }
    
    public boolean hardDelete(String connectorId) {
        log.warn("Hard deleting all versions of connector: {}", connectorId);
        List<ConnectorDocument> allVersions = repository.findAllVersionsByConnectorId(connectorId);
        repository.deleteAll(allVersions);
        return !allVersions.isEmpty();
    }
}