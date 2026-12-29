package com.logsentinel.model;

import java.time.Instant;

public record Alert(String serviceName, int errorCount, String alertMessage, Instant triggeredAt) {
}
