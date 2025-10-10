package com.seaspace.connector.engine.model;

import java.util.List;
import java.util.Optional;

public class ConnectorConfig {
    private String version;
    private String id;
    private String name;
    private RuntimeConfig runtime;
    private AuthConfig auth;
    private List<Operation> operations;

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public RuntimeConfig getRuntime() { return runtime; }
    public void setRuntime(RuntimeConfig runtime) { this.runtime = runtime; }

    public AuthConfig getAuth() { return auth; }
    public void setAuth(AuthConfig auth) { this.auth = auth; }

    public List<Operation> getOperations() { return operations; }
    public void setOperations(List<Operation> operations) { this.operations = operations; }

    public Operation findOperation(String id) {
        if (operations == null) return null;
        Optional<Operation> found = operations.stream()
                .filter(o -> o.getId().equalsIgnoreCase(id))
                .findFirst();
        return found.orElse(null);
    }

    @Override
    public String toString() {
        return "ConnectorConfig{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", operations=" + (operations != null ? operations.size() : 0) +
                '}';
    }
}
