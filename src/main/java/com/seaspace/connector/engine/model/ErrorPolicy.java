package com.seaspace.connector.engine.model;

import java.util.List;

public class ErrorPolicy {
    private List<Integer> retryOn;

    public List<Integer> getRetryOn() { return retryOn; }
    public void setRetryOn(List<Integer> retryOn) { this.retryOn = retryOn; }
}