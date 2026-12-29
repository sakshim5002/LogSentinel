package com.logsentinel.api;

import com.logsentinel.config.AppConfig;
import com.logsentinel.ingestion.LogWatcher;
import com.logsentinel.metrics.IngestionMetrics;
import com.logsentinel.persistence.Database;
import io.javalin.Javalin;

import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;

public class ApiServer implements AutoCloseable {
    private final Javalin server;
    private final Instant startedAt = Instant.now();

    public ApiServer(AppConfig config, Database database, LogWatcher watcher,
                     IngestionMetrics metrics) {
        server = Javalin.create(javalinConfig -> javalinConfig.jsonMapper(
                        new com.logsentinel.api.JacksonJsonMapper()))
                .get("/health", context -> context.json(java.util.Map.of(
                        "status", "UP",
                        "uptimeSeconds", Duration.between(startedAt, Instant.now()).toSeconds(),
                        "watcherActive", watcher.isRunning(),
                        "metrics", metrics.snapshot()
                )))
                .get("/logs/errors", context -> {
                    int limit = context.queryParamAsClass("limit", Integer.class)
                            .getOrDefault(config.apiLimit());
                    try {
                        context.json(database.recentErrors(limit));
                    } catch (SQLException e) {
                        context.status(503).json(java.util.Map.of("error",
                                "Database unavailable"));
                    }
                })
                .get("/stats/summary", context -> {
                    try {
                        context.json(database.summary());
                    } catch (SQLException e) {
                        context.status(503).json(java.util.Map.of("error",
                                "Database unavailable"));
                    }
                })
                .get("/alerts", context -> {
                    int limit = context.queryParamAsClass("limit", Integer.class)
                            .getOrDefault(config.apiLimit());
                    try {
                        context.json(database.alerts(limit));
                    } catch (SQLException e) {
                        context.status(503).json(java.util.Map.of("error",
                                "Database unavailable"));
                    }
                })
                .start(config.port());
    }

    @Override
    public void close() {
        server.stop();
    }
}
