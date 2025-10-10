package com.seaspace.connector.engine.model;

public class AuthConfig {
    private String type;                // custom-call, basic, bearer, oauth2, none
    private RequestConfig request;      // chamada de autenticação
    private ResponseMapping response;   // como extrair token, expiração, etc.
    private String cacheKey;            // chave opcional de cache

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public RequestConfig getRequest() { return request; }
    public void setRequest(RequestConfig request) { this.request = request; }

    public ResponseMapping getResponse() { return response; }
    public void setResponse(ResponseMapping response) { this.response = response; }

    public String getCacheKey() { return cacheKey; }
    public void setCacheKey(String cacheKey) { this.cacheKey = cacheKey; }
}
