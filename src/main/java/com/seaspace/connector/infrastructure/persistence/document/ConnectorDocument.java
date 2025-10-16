package com.seaspace.connector.infrastructure.persistence.document;

import com.seaspace.connector.domain.model.ConnectorConfig;
import java.time.LocalDateTime;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document(collection = "connectors")
@CompoundIndex(
        name = "connectorId_active_unique_idx",
        def = "{'connectorId': 1, 'active': 1}",
        unique = true,
        partialFilter = "{'active': true}")
public class ConnectorDocument {
    @Id
    private String id;

    @Indexed(name = "connectorId_search_idx")
    private String connectorId;

    @Version
    private Long version;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    private String createdBy;
    private String updatedBy;

    private ConnectorConfig config;

    private boolean active = true;

    // Audit fields
    private String changeDescription;
    private String previousVersion;
}
