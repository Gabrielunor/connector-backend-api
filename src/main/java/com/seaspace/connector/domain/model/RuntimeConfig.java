package com.seaspace.connector.domain.model;

import java.util.List;
import lombok.Data;

@Data
public class RuntimeConfig {
    private String baseUrl;
    private List<HeaderItem> defaultHeaders;
    private PolicyConfig policies;
}
