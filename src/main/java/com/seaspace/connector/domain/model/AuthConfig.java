package com.seaspace.connector.domain.model;

import lombok.Data;

@Data
public class AuthConfig {
    private String type;
    private RequestConfig request;
    private ResponseMapping response;
    private String cacheKey;
}
