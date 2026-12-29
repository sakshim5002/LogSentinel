package com.logsentinel.ingestion;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.function.Consumer;

public class LogWatcher implements AutoCloseable {
    private final Path directory;
    private final Consumer<String> lineConsumer;
    private final ExecutorService executor;
    private final Map<Path, Long> offsets = new ConcurrentHashMap<>();
    private volatile boolean running;
    private WatchService watchService;
    private final StringBuilder pending = new StringBuilder();

    public LogWatcher(Path directory, Consumer<String> lineConsumer, ExecutorService executor) throws IOException {
        this.directory = directory.toAbsolutePath().normalize();
        this.lineConsumer = lineConsumer;
        this.executor = executor;
        Files.createDirectories(directory);
    }

    public boolean isRunning() {
        return watchService != null && running;
    }

    public void start() throws IOException {
        watchService = directory.getFileSystem().newWatchService();
        directory.register(watchService,
                StandardWatchEventKinds.ENTRY_CREATE,
                StandardWatchEventKinds.ENTRY_MODIFY);
        try (java.util.stream.Stream<Path> files = Files.list(directory)) {
            files.filter(path -> path.toString().endsWith(".log")).forEach(path -> {
                try {
                    offsets.put(path, Files.size(path));
                } catch (IOException ignored) {
                }
            });
        }
        running = true;
        executor.submit(this::watchLoop);
    }

    private void watchLoop() {
        while (running) {
            WatchKey key;
            try {
                key = watchService.take();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
            for (WatchEvent<?> event : key.pollEvents()) {
                if (event.kind() == StandardWatchEventKinds.OVERFLOW) continue;
                Path name = (Path) event.context();
                Path file = directory.resolve(name);
                if (!file.toString().endsWith(".log")) continue;
                offsets.putIfAbsent(file, 0L);
                readAppended(file);
            }
            if (!key.reset()) break;
        }
    }

    private synchronized void readAppended(Path file) {
        try (java.nio.channels.FileChannel channel = java.nio.channels.FileChannel.open(file,
                java.nio.file.StandardOpenOption.READ)) {
            long offset = offsets.getOrDefault(file, 0L);
            long size = channel.size();
            if (size < offset) offset = 0;
            if (size == offset) return;
            channel.position(offset);
            ByteBuffer buffer = ByteBuffer.allocate(8192);
            while (channel.read(buffer) != -1) {
                buffer.flip();
                pending.append(StandardCharsets.UTF_8.decode(buffer));
                buffer.clear();
            }
            offsets.put(file, size);
        } catch (IOException e) {
            return;
        }
        emitCompleteLines();
    }

    private void emitCompleteLines() {
        int newline;
        while ((newline = pending.indexOf("\n")) >= 0) {
            String line = pending.substring(0, newline).replace("\r", "");
            pending.delete(0, newline + 1);
            if (!line.isBlank()) lineConsumer.accept(line);
        }
    }

    @Override
    public void close() throws IOException {
        running = false;
        if (watchService != null) watchService.close();
    }
}
