package com.seaspace.connector.domain.model;

import java.time.LocalDateTime;

public class ConnectorVersion {
    private final String id;
    private final String connectorId;
    private final Long version;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
    private final String createdBy;
    private final String updatedBy;
    private final boolean active;
    private final String changeDescription;
    private final String previousVersion;
    private final ConnectorConfig config;

    public ConnectorVersion(
            String id,
            String connectorId,
            Long version,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            String createdBy,
            String updatedBy,
            boolean active,
            String changeDescription,
            String previousVersion,
            ConnectorConfig config) {
        this.id = id;
        this.connectorId = connectorId;
        this.version = version;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.active = active;
        this.changeDescription = changeDescription;
        this.previousVersion = previousVersion;
        this.config = config;
    }

    public String getId() {
        return id;
    }

    public String getConnectorId() {
        return connectorId;
    }

    public Long getVersion() {
        return version;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public boolean isActive() {
        return active;
    }

    public String getChangeDescription() {
        return changeDescription;
    }

    public String getPreviousVersion() {
        return previousVersion;
    }

    public ConnectorConfig getConfig() {
        return config;
    }
}
