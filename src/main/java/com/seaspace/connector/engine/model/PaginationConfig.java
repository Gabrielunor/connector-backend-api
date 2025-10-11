package com.seaspace.connector.engine.model;

import lombok.Data;

@Data
public class PaginationConfig {
    private String type; // link, offset, cursor, none
    private String nextPath; // JsonPath
    private boolean absolute; // se o nextPageUrl é absoluto
}
