package com.logsentinel.metrics;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class IngestionMetrics {
    private final AtomicLong linesProcessed = new AtomicLong();
    private final AtomicLong malformedLines = new AtomicLong();
    private final AtomicInteger retryQueueSize = new AtomicInteger();
    private final ConcurrentHashMap<String, AtomicInteger> serviceErrorCounts = new ConcurrentHashMap<>();

    public void processed() { linesProcessed.incrementAndGet(); }
    public void malformed() { malformedLines.incrementAndGet(); }
    public void setRetryQueueSize(int size) { retryQueueSize.set(size); }
    public void error(String service) {
        serviceErrorCounts.computeIfAbsent(service, key -> new AtomicInteger()).incrementAndGet();
    }

    public long linesProcessed() { return linesProcessed.get(); }
    public long malformedLines() { return malformedLines.get(); }
    public int retryQueueSize() { return retryQueueSize.get(); }

    public Object snapshot() {
        return java.util.Map.of(
                "linesProcessed", linesProcessed(),
                "malformedLines", malformedLines(),
                "retryQueueSize", retryQueueSize()
        );
    }
}
