package com.seaspace.connector.infrastructure.persistence.adapter;

import com.seaspace.connector.domain.model.ConnectorConfig;
import com.seaspace.connector.domain.model.ConnectorVersion;
import com.seaspace.connector.domain.port.outbound.ConnectorRepositoryPort;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnMissingBean(MongoConnectorPersistenceAdapter.class)
@Slf4j
public class InMemoryConnectorRepositoryAdapter implements ConnectorRepositoryPort {

    private final Map<String, ConnectorConfig> registry = new ConcurrentHashMap<>();

    @Override
    public void save(ConnectorConfig config, String user, String changeDescription) {
        registry.put(config.getId(), config);
        log.debug(
                "Stored connector={} in memory by user={} reason={}", config.getId(), user, changeDescription);
    }

    @Override
    public ConnectorConfig findActive(String connectorId) {
        return registry.get(connectorId);
    }

    @Override
    public boolean exists(String connectorId) {
        return registry.containsKey(connectorId);
    }

    @Override
    public boolean deactivate(String connectorId, String user, String changeDescription) {
        log.debug("Removing connector={} from in-memory registry by user={} reason={}",
                connectorId, user, changeDescription);
        return registry.remove(connectorId) != null;
    }

    @Override
    public List<ConnectorConfig> findAllActive() {
        return new ArrayList<>(registry.values());
    }

    @Override
    public List<ConnectorVersion> findHistory(String connectorId) {
        return List.of();
    }

    @Override
    public Optional<ConnectorVersion> findActiveVersion(String connectorId) {
        ConnectorConfig config = registry.get(connectorId);
        if (config == null) {
            return Optional.empty();
        }
        return Optional.of(new ConnectorVersion(
                connectorId,
                connectorId,
                1L,
                null,
                null,
                userOrSystem(),
                userOrSystem(),
                true,
                "In-memory version",
                null,
                config));
    }

    @Override
    public Optional<ConnectorConfig> findVersionById(String documentId) {
        return Optional.ofNullable(registry.get(documentId));
    }

    @Override
    public boolean hardDelete(String connectorId) {
        return registry.remove(connectorId) != null;
    }

    private String userOrSystem() {
        return "system";
    }
}
