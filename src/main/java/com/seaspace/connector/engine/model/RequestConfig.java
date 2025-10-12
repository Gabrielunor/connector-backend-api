package com.seaspace.connector.engine.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.util.List;
import java.util.Map;
import lombok.Data;
import org.springframework.http.HttpMethod;

@Data
public class RequestConfig {
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @JsonSerialize(using = ToStringSerializer.class)
    private HttpMethod method;

    private String url;
    private List<HeaderItem> headers;
    private Map<String, Object> body;
    private Map<String, Object> query;

    @JsonIgnore
    public HttpMethod getMethod() {
        return method;
    }

    @JsonProperty("method")
    public String getMethodText() {
        return method != null ? method.name() : null;
    }
}
