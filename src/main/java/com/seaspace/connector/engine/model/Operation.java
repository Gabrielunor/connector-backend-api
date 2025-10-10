package com.seaspace.connector.engine.model;

public class Operation {
    private String id;
    private RequestConfig request;
    private PaginationConfig pagination;
    private ResponseMapping response;
    private ErrorPolicy errors;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public RequestConfig getRequest() { return request; }
    public void setRequest(RequestConfig request) { this.request = request; }

    public PaginationConfig getPagination() { return pagination; }
    public void setPagination(PaginationConfig pagination) { this.pagination = pagination; }

    public ResponseMapping getResponse() { return response; }
    public void setResponse(ResponseMapping response) { this.response = response; }

    public ErrorPolicy getErrors() { return errors; }
    public void setErrors(ErrorPolicy errors) { this.errors = errors; }
}
