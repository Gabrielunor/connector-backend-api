package com.seaspace.connector.engine.service;

import com.seaspace.connector.engine.model.ConnectorConfig;
import org.springframework.stereotype.Service;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ConnectorRegistry {
    private final ConcurrentHashMap<String, ConnectorConfig> registry = new ConcurrentHashMap<>();
    public void register(ConnectorConfig cfg) { registry.put(cfg.getId(), cfg); }
    public ConnectorConfig get(String id) { return registry.get(id); }
}
