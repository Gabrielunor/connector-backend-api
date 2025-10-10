package com.seaspace.connector.engine.service;

import java.util.Collections;
import java.util.Map;

public class AuthResult {
    private final String token;
    private final Map<String, Object> context;

    public AuthResult(String token, Map<String, Object> context) {
        this.token = token == null ? "" : token;
        this.context = context == null ? Map.of() : context;
    }

    public String token() {
        return token;
    }

    public Map<String, Object> context() {
        return context;
    }

    public static AuthResult empty() {
        return new AuthResult("", Collections.emptyMap());
    }
}
