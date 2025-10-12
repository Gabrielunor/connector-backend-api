package com.seaspace.connector.engine.service;

import com.seaspace.connector.engine.model.ConnectorConfig;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnMissingBean(PersistentConnectorRegistry.class)
public class InMemoryConnectorRegistry implements ConnectorRegistry {
    private final ConcurrentHashMap<String, ConnectorConfig> registry = new ConcurrentHashMap<>();

    @Override
    public void register(ConnectorConfig config) {
        registry.put(config.getId(), config);
    }

    @Override
    public ConnectorConfig get(String id) {
        return registry.get(id);
    }

    @Override
    public boolean contains(String id) {
        return registry.containsKey(id);
    }

    @Override
    public boolean remove(String id) {
        return registry.remove(id) != null;
    }
}
