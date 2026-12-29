package com.logsentinel;

import com.logsentinel.alert.AlertEngine;
import com.logsentinel.alert.ConsoleAlertObserver;
import com.logsentinel.api.ApiServer;
import com.logsentinel.config.AppConfig;
import com.logsentinel.ingestion.LogProcessor;
import com.logsentinel.ingestion.LogWatcher;
import com.logsentinel.metrics.IngestionMetrics;
import com.logsentinel.persistence.Database;

import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class LogSentinelApplication {
    public static void main(String[] args) throws Exception {
        AppConfig config = AppConfig.fromEnvironment();
        ExecutorService workers = Executors.newFixedThreadPool(config.workerThreads());
        Database database = new Database(config);
        IngestionMetrics metrics = new IngestionMetrics();
        AlertEngine alertEngine = new AlertEngine(config.alertWindow(), config.alertThreshold());
        alertEngine.addObserver(new ConsoleAlertObserver());
        LogProcessor processor = new LogProcessor(alertEngine, database, metrics);
        LogWatcher watcher = new LogWatcher(Path.of(config.logDirectory()),
                line -> workers.submit(() -> processor.process(line)), workers);
        ApiServer api = new ApiServer(config, database, watcher, metrics);
        watcher.start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                api.close();
                watcher.close();
                processor.close();
                workers.shutdown();
                workers.awaitTermination(5, TimeUnit.SECONDS);
                database.close();
            } catch (Exception ignored) {
            }
        }));

        System.out.printf("LogSentinel listening on http://localhost:%d, watching %s%n",
                config.port(), Path.of(config.logDirectory()).toAbsolutePath());
        Thread.currentThread().join();
    }
}
