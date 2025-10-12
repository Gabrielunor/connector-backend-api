package com.seaspace.connector.engine.service;

import com.seaspace.connector.engine.model.ConnectorConfig;

public interface ConnectorRegistry {
    void register(ConnectorConfig config);

    ConnectorConfig get(String id);

    boolean contains(String id);

    boolean remove(String id);
}
