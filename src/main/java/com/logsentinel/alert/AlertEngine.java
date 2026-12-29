package com.logsentinel.alert;

import com.logsentinel.model.Alert;
import com.logsentinel.model.LogEvent;
import com.logsentinel.model.LogLevel;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AlertEngine {
    private final Duration window;
    private final int threshold;
    private final Map<String, Deque<Instant>> errorWindows = new ConcurrentHashMap<>();
    private final Map<String, Instant> lastTriggered = new ConcurrentHashMap<>();
    private final List<AlertObserver> observers = new ArrayList<>();

    public AlertEngine(Duration window, int threshold) {
        this.window = window;
        this.threshold = threshold;
    }

    public void addObserver(AlertObserver observer) {
        observers.add(observer);
    }

    public List<Alert> evaluate(LogEvent event) {
        if (event.logLevel() != LogLevel.ERROR && event.logLevel() != LogLevel.FATAL) {
            return List.of();
        }
        Deque<Instant> timestamps = errorWindows.computeIfAbsent(
                event.serviceName(), key -> new ArrayDeque<>());
        synchronized (timestamps) {
            Instant cutoff = event.timestamp().minus(window);
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
                timestamps.removeFirst();
            }
            timestamps.addLast(event.timestamp());
            int count = timestamps.size();
            if (count > threshold) {
                Instant previous = lastTriggered.get(event.serviceName());
                if (previous != null && !previous.isBefore(event.timestamp().minus(window))) {
                    return List.of();
                }
                Alert alert = new Alert(event.serviceName(), count,
                        "Service " + event.serviceName() + " exceeded " + threshold +
                                " errors in " + window.toSeconds() + " seconds", event.timestamp());
                lastTriggered.put(event.serviceName(), event.timestamp());
                for (AlertObserver observer : observers) {
                    observer.onAlert(alert);
                }
                return List.of(alert);
            }
        }
        return List.of();
    }
}
