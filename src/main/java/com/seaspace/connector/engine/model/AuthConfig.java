package com.seaspace.connector.engine.model;

import lombok.Data;

@Data
public class AuthConfig {
    private String type;
    private RequestConfig request;
    private ResponseMapping response;
    private String cacheKey;
}
