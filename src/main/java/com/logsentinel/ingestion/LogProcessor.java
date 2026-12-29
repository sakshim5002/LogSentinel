package com.logsentinel.ingestion;

import com.logsentinel.alert.AlertEngine;
import com.logsentinel.metrics.IngestionMetrics;
import com.logsentinel.model.Alert;
import com.logsentinel.model.LogEvent;
import com.logsentinel.model.LogLevel;
import com.logsentinel.parser.LogParser;
import com.logsentinel.persistence.Database;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class LogProcessor implements AutoCloseable {
    private final LogParser parser = new LogParser();
    private final AlertEngine alertEngine;
    private final Database database;
    private final IngestionMetrics metrics;
    private final CopyOnWriteArrayList<LogEvent> eventQueue = new CopyOnWriteArrayList<>();
    private final ScheduledExecutorService retryScheduler = Executors.newSingleThreadScheduledExecutor();

    public LogProcessor(AlertEngine alertEngine, Database database, IngestionMetrics metrics) {
        this.alertEngine = alertEngine;
        this.database = database;
        this.metrics = metrics;
        alertEngine.addObserver(alert -> persistAlert(alert));
        retryScheduler.scheduleWithFixedDelay(this::flushEvents, 1, 1, TimeUnit.SECONDS);
    }

    public void process(String line) {
        Optional<LogEvent> parsed = parser.parse(line);
        if (parsed.isEmpty()) {
            metrics.malformed();
            return;
        }
        LogEvent event = parsed.get();
        metrics.processed();
        if (event.logLevel() == LogLevel.ERROR || event.logLevel() == LogLevel.FATAL) {
            metrics.error(event.serviceName());
            eventQueue.add(event);
            alertEngine.evaluate(event);
        }
    }

    private void persistAlert(Alert alert) {
        try {
            database.insertAlert(alert);
        } catch (SQLException e) {
            System.err.println("Could not persist alert; retry is unavailable for this record: " + e.getMessage());
        }
    }

    private void flushEvents() {
        if (eventQueue.isEmpty()) {
            metrics.setRetryQueueSize(0);
            return;
        }
        List<LogEvent> batch = new ArrayList<>(eventQueue);
        try {
            database.insertEvents(batch);
            eventQueue.removeAll(batch);
            metrics.setRetryQueueSize(eventQueue.size());
        } catch (SQLException e) {
            metrics.setRetryQueueSize(eventQueue.size());
            System.err.println("Database unavailable; retaining " + eventQueue.size() +
                    " events for retry: " + e.getMessage());
        }
    }

    @Override
    public void close() {
        retryScheduler.shutdownNow();
        flushEvents();
    }
}
