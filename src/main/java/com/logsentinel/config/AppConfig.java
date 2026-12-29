package com.logsentinel.config;

import java.time.Duration;

public record AppConfig(
        String logDirectory,
        int port,
        Duration alertWindow,
        int alertThreshold,
        int workerThreads,
        int apiLimit,
        String jdbcUrl,
        String jdbcUsername,
        String jdbcPassword,
        String jdbcDriver
) {
    public static AppConfig fromEnvironment() {
        return new AppConfig(
                System.getProperty("LOG_DIRECTORY", System.getenv().getOrDefault("LOG_DIRECTORY", "./logs")),
                Integer.parseInt(System.getProperty("PORT", System.getenv().getOrDefault("PORT", "7070"))),
                Duration.ofSeconds(Long.parseLong(System.getProperty("ALERT_WINDOW_SECONDS",
                        System.getenv().getOrDefault("ALERT_WINDOW_SECONDS", "10")))),
                Integer.parseInt(System.getProperty("ALERT_THRESHOLD",
                        System.getenv().getOrDefault("ALERT_THRESHOLD", "5"))),
                Integer.parseInt(System.getProperty("WORKER_THREADS",
                        System.getenv().getOrDefault("WORKER_THREADS", "4"))),
                Integer.parseInt(System.getProperty("API_LIMIT",
                        System.getenv().getOrDefault("API_LIMIT", "20"))),
                System.getProperty("JDBC_URL", System.getenv().getOrDefault("JDBC_URL",
                        "jdbc:h2:file:./data/logsentinel;MODE=MySQL;DATABASE_TO_LOWER=TRUE")),
                System.getProperty("JDBC_USERNAME", System.getenv().getOrDefault("JDBC_USERNAME", "sa")),
                System.getProperty("JDBC_PASSWORD", System.getenv().getOrDefault("JDBC_PASSWORD", "")),
                System.getProperty("JDBC_DRIVER", System.getenv().getOrDefault("JDBC_DRIVER", "org.h2.Driver"))
        );
    }
}
