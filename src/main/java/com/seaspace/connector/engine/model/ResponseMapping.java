package com.seaspace.connector.engine.model;

import java.util.Map;

public class ResponseMapping {
    private String extract;             // JsonPath para selecionar a lista
    private Map<String, Object> map;    // Map de campos (output -> JsonPath)
    private String token;               // usado em auth
    private String expiresIn;
    private TokenPlacement tokenPlacement;

    public String getExtract() { return extract; }
    public void setExtract(String extract) { this.extract = extract; }

    public Map<String, Object> getMap() { return map; }
    public void setMap(Map<String, Object> map) { this.map = map; }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getExpiresIn() { return expiresIn; }
    public void setExpiresIn(String expiresIn) { this.expiresIn = expiresIn; }

    public TokenPlacement getTokenPlacement() { return tokenPlacement; }
    public void setTokenPlacement(TokenPlacement tokenPlacement) { this.tokenPlacement = tokenPlacement; }

    public static class TokenPlacement {
        private String type;   // header, query, body
        private String name;
        private String format;

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getFormat() { return format; }
        public void setFormat(String format) { this.format = format; }
    }
}
