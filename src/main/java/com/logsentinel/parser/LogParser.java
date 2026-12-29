package com.logsentinel.parser;

import com.logsentinel.model.LogEvent;
import com.logsentinel.model.LogLevel;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LogParser {
    private static final Pattern LINE_PATTERN = Pattern.compile(
            "^([0-9]{4}-[0-9]{2}-[0-9]{2}[T ][0-9]{2}:[0-9]{2}:[0-9]{2}" +
            "(?:[.,][0-9]{1,9})?(?:Z|[+-][0-9]{2}:?[0-9]{2})?)" +
            "\\s+\\[(INFO|WARN|ERROR|FATAL)]\\s+\\[([^\\]]+)]\\s*(.*)$");

    private static final DateTimeFormatter LOCAL = new DateTimeFormatterBuilder()
            .appendPattern("yyyy-MM-dd['T' ]HH:mm:ss")
            .optionalStart().appendFraction(ChronoField.MILLI_OF_SECOND, 0, 9, true).optionalEnd()
            .toFormatter();

    private static final DateTimeFormatter OFFSET = new DateTimeFormatterBuilder()
            .appendPattern("yyyy-MM-dd['T' ]HH:mm:ss")
            .optionalStart().appendFraction(ChronoField.MILLI_OF_SECOND, 0, 9, true).optionalEnd()
            .appendOffsetId()
            .toFormatter();

    public Optional<LogEvent> parse(String rawLine) {
        if (rawLine == null || rawLine.isBlank()) {
            return Optional.empty();
        }
        Matcher matcher = LINE_PATTERN.matcher(rawLine.trim());
        if (!matcher.matches()) {
            return Optional.empty();
        }
        Instant timestamp = parseTimestamp(matcher.group(1));
        if (timestamp == null) {
            return Optional.empty();
        }
        String service = matcher.group(3).trim();
        String message = matcher.group(4).trim();
        if (service.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new LogEvent(timestamp, LogLevel.valueOf(matcher.group(2)),
                service, message));
    }

    static Instant parseTimestamp(String value) {
        String normalized = value.replace(',', '.');
        try {
            if (normalized.endsWith("Z")) {
                return Instant.parse(normalized);
            }
            if (normalized.matches(".*[+-][0-9]{2}:?[0-9]{2}$")) {
                normalized = normalized.replace(' ', 'T');
                return OffsetDateTime.parse(normalized, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toInstant();
            }
            normalized = normalized.replace(' ', 'T');
            LocalDateTime local = LocalDateTime.parse(normalized,
                    DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            return local.toInstant(ZoneOffset.UTC);
        } catch (RuntimeException ignored) {
            return null;
        }
    }
}
