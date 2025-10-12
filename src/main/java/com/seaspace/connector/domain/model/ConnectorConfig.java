package com.seaspace.connector.domain.model;

import java.util.List;
import java.util.Optional;
import lombok.Data;

@Data
public class ConnectorConfig {
    private String version;
    private String id;
    private String name;
    private RuntimeConfig runtime;
    private AuthConfig auth;
    private List<Operation> operations;

    public Operation findOperation(String id) {
        if (operations == null) return null;
        Optional<Operation> found =
                operations.stream().filter(o -> o.getId().equalsIgnoreCase(id)).findFirst();
        return found.orElse(null);
    }

    @Override
    public String toString() {
        return "ConnectorConfig{"
                + "id='"
                + id
                + '\''
                + ", name='"
                + name
                + '\''
                + ", operations="
                + (operations != null ? operations.size() : 0)
                + '}';
    }
}
