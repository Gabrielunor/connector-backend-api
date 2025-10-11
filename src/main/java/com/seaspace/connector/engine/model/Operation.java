package com.seaspace.connector.engine.model;

import lombok.Data;

@Data
public class Operation {
    private String id;
    private RequestConfig request;
    private PaginationConfig pagination;
    private ResponseMapping response;
    private ErrorPolicy errors;
}
