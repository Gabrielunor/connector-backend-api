package com.seaspace.connector.domain.port.outbound;

import com.seaspace.connector.domain.model.ConnectorConfig;
import com.seaspace.connector.domain.model.ConnectorVersion;
import java.util.List;
import java.util.Optional;

public interface ConnectorRepositoryPort {

    void save(ConnectorConfig config, String user, String changeDescription);

    ConnectorConfig findActive(String connectorId);

    boolean exists(String connectorId);

    boolean deactivate(String connectorId, String user, String changeDescription);

    List<ConnectorConfig> findAllActive();

    List<ConnectorVersion> findHistory(String connectorId);

    Optional<ConnectorVersion> findActiveVersion(String connectorId);

    Optional<ConnectorConfig> findVersionById(String documentId);

    boolean hardDelete(String connectorId);
}
