package com.seaspace.connector.engine.model;

import java.util.List;
import lombok.Data;

@Data
public class ErrorPolicy {
    private List<Integer> retryOn;
}
