package com.seaspace.connector.infrastructure.persistence.repository;

import com.seaspace.connector.infrastructure.persistence.document.ConnectorDocument;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface MongoConnectorRepository extends MongoRepository<ConnectorDocument, String> {

    Optional<ConnectorDocument> findByConnectorIdAndActiveTrue(String connectorId);

    List<ConnectorDocument> findByConnectorIdOrderByVersionDesc(String connectorId);

    List<ConnectorDocument> findByActiveTrue();

    @Query("{ 'connectorId': ?0, 'active': true }")
    Optional<ConnectorDocument> findActiveConnector(String connectorId);

    @Query("{ 'connectorId': ?0 }")
    List<ConnectorDocument> findAllVersionsByConnectorId(String connectorId);

    boolean existsByConnectorIdAndActiveTrue(String connectorId);

    @Query("{ 'connectorId': ?0, 'active': true }")
    Optional<ConnectorDocument> findActiveConnectorForUpdate(String connectorId);
}
