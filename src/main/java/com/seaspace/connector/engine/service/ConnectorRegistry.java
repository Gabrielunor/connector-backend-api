package com.seaspace.connector.engine.service;

import com.seaspace.connector.engine.model.ConnectorConfig;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class ConnectorRegistry {
    private final ConcurrentHashMap<String, ConnectorConfig> registry = new ConcurrentHashMap<>();

    public void register(ConnectorConfig cfg) {
        registry.put(cfg.getId(), cfg);
    }

    public ConnectorConfig get(String id) {
        return registry.get(id);
    }

    public boolean contains(String id) {
        return registry.containsKey(id);
    }

    public boolean remove(String id) {
        return registry.remove(id) != null;
    }
}
