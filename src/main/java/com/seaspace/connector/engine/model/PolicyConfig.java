package com.seaspace.connector.engine.model;

public class PolicyConfig {
    private int timeoutMs;
    private RetryPolicy retry;
    private RateLimitPolicy rateLimit;

    public int getTimeoutMs() { return timeoutMs; }
    public void setTimeoutMs(int timeoutMs) { this.timeoutMs = timeoutMs; }

    public RetryPolicy getRetry() { return retry; }
    public void setRetry(RetryPolicy retry) { this.retry = retry; }

    public RateLimitPolicy getRateLimit() { return rateLimit; }
    public void setRateLimit(RateLimitPolicy rateLimit) { this.rateLimit = rateLimit; }

    public static class RetryPolicy {
        private int maxAttempts;
        private int backoffMs;

        public int getMaxAttempts() { return maxAttempts; }
        public void setMaxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; }

        public int getBackoffMs() { return backoffMs; }
        public void setBackoffMs(int backoffMs) { this.backoffMs = backoffMs; }
    }

    public static class RateLimitPolicy {
        private int permitsPerSecond;

        public int getPermitsPerSecond() { return permitsPerSecond; }
        public void setPermitsPerSecond(int permitsPerSecond) { this.permitsPerSecond = permitsPerSecond; }
    }
}
