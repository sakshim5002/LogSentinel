package com.logsentinel.simulator;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.concurrent.ThreadLocalRandom;

public class LogSimulator {
    public static void main(String[] args) throws Exception {
        int count = args.length > 0 ? Integer.parseInt(args[0]) : 20;
        Path logDirectory = Path.of(args.length > 1 ? args[1] : "./logs");
        Files.createDirectories(logDirectory);
        Path file = logDirectory.resolve("simulator.log");
        String[] services = {"payments", "auth", "inventory"};
        for (int i = 0; i < count; i++) {
            String level = i % 3 == 0 ? "ERROR" : (i % 5 == 0 ? "FATAL" : "INFO");
            String service = services[ThreadLocalRandom.current().nextInt(services.length)];
            String line = String.format("%s [%s] [%s] Simulated event %d%n",
                    Instant.now(), level, service, i);
            Files.writeString(file, line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            Thread.sleep(100);
        }
        System.out.println("Wrote " + count + " simulated lines to " + file.toAbsolutePath());
    }
}
