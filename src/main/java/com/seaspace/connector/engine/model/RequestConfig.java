package com.seaspace.connector.engine.model;

import java.util.List;
import org.springframework.http.HttpMethod;
import java.util.Map;

public class RequestConfig {
    private HttpMethod method;              // GET, POST, PUT, etc
    private String url;
    private List<HeaderItem> headers;
    private Map<String, Object> body;
    private Map<String, Object> query;

    public HttpMethod getMethod() { return method; }
    public void setMethod(HttpMethod method) { this.method = method; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public List<HeaderItem> getHeaders() { return headers; }
    public void setHeaders(List<HeaderItem> headers) { this.headers = headers; }

    public Map<String, Object> getBody() { return body; }
    public void setBody(Map<String, Object> body) { this.body = body; }

    public Map<String, Object> getQuery() { return query; }
    public void setQuery(Map<String, Object> query) { this.query = query; }
}
