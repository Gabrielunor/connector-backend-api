package com.seaspace.connector.engine.model;

import lombok.Data;

@Data
public class PolicyConfig {
    private int timeoutMs;
    private RetryPolicy retry;
    private RateLimitPolicy rateLimit;

    @Data
    public static class RetryPolicy {
        private int maxAttempts;
        private int backoffMs;
    }

    @Data
    public static class RateLimitPolicy {
        private int permitsPerSecond;
    }
}
