package com.logsentinel.parser;

import com.logsentinel.model.LogLevel;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogParserTest {
    private final LogParser parser = new LogParser();

    @Test
    void parsesValidLine() {
        var event = parser.parse("2026-12-29T11:11:49.587Z [ERROR] [payments] Database timeout");

        assertTrue(event.isPresent());
        assertEquals(LogLevel.ERROR, event.get().logLevel());
        assertEquals("payments", event.get().serviceName());
        assertEquals("Database timeout", event.get().message());
    }

    @Test
    void rejectsMalformedLine() {
        assertTrue(parser.parse("this is not a log").isEmpty());
    }

    @Test
    void acceptsLocalTimestamp() {
        Optional<?> event = parser.parse("2026-12-29 11:11:49 [FATAL] [auth] Connection lost");
        assertTrue(event.isPresent());
    }
}
