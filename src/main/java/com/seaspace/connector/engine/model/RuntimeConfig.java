package com.seaspace.connector.engine.model;

import java.util.List;

public class RuntimeConfig {
    private String baseUrl;
    private List<HeaderItem> defaultHeaders;
    private PolicyConfig policies;

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public List<HeaderItem> getDefaultHeaders() { return defaultHeaders; }
    public void setDefaultHeaders(List<HeaderItem> defaultHeaders) { this.defaultHeaders = defaultHeaders; }

    public PolicyConfig getPolicies() { return policies; }
    public void setPolicies(PolicyConfig policies) { this.policies = policies; }
}
