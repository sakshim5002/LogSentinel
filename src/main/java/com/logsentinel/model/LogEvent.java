package com.logsentinel.model;

import java.time.Instant;

public record LogEvent(Instant timestamp, LogLevel logLevel, String serviceName, String message) {
}
