package com.seaspace.connector.engine.model;

import java.util.Map;
import lombok.Data;

@Data
public class ResponseMapping {
    private String extract;
    private Map<String, Object> map;
    private String token;
    private String expiresIn;
    private TokenPlacement tokenPlacement;

    @Data
    public static class TokenPlacement {
        private String type;
        private String name;
        private String format;
    }
}
