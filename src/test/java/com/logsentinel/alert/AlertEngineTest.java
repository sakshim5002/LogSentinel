package com.logsentinel.alert;

import com.logsentinel.model.LogEvent;
import com.logsentinel.model.LogLevel;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AlertEngineTest {
    @Test
    void triggersAfterThresholdIsExceeded() {
        AlertEngine engine = new AlertEngine(Duration.ofSeconds(10), 5);
        Instant now = Instant.parse("2026-12-29T11:11:49Z");
        List<?> alerts = List.of();

        for (int i = 0; i < 6; i++) {
            alerts = engine.evaluate(new LogEvent(
                    now.plusSeconds(i), LogLevel.ERROR, "payments", "failure"));
        }

        assertEquals(1, alerts.size());
        assertEquals("payments", ((com.logsentinel.model.Alert) alerts.get(0)).serviceName());
    }

    @Test
    void ignoresInfoAndWarn() {
        AlertEngine engine = new AlertEngine(Duration.ofSeconds(10), 1);
        var event = new LogEvent(Instant.now(), LogLevel.INFO, "auth", "ok");
        assertEquals(0, engine.evaluate(event).size());
    }
}
