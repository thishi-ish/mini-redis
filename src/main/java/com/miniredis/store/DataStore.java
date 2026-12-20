package com.miniredis.store;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

public class DataStore {
    private static class ValueEntry {
        final String value;
        volatile long expireAtMillis; // -1 means no expiration

        ValueEntry(String value, long expireAtMillis) {
            this.value = value;
            this.expireAtMillis = expireAtMillis;
        }

        boolean isExpired() {
            return expireAtMillis != -1 && System.currentTimeMillis() > expireAtMillis;
        }
    }

    private final ConcurrentHashMap<String, ValueEntry> store = new ConcurrentHashMap<>();
    private final ScheduledExecutorService cleaner = Executors.newSingleThreadScheduledExecutor();
    private final Path aofPath = Paths.get("appendonly.aof");
    private final Object aofLock = new Object();

    public DataStore(boolean enablePersistence) {
        if (enablePersistence) {
            loadFromAof();
        }
        cleaner.scheduleAtFixedRate(this::evictExpiredKeys, 1, 1, TimeUnit.SECONDS);
    }

    public void set(String key, String value, long ttlSeconds, boolean logToAof) {
        long expireAt = (ttlSeconds > 0) ? System.currentTimeMillis() + (ttlSeconds * 1000L) : -1;
        store.put(key, new ValueEntry(value, expireAt));
        if (logToAof) {
            appendAof("SET " + key + " " + value + (ttlSeconds > 0 ? " EX " + ttlSeconds : ""));
        }
    }

    public String get(String key) {
        ValueEntry entry = store.get(key);
        if (entry == null) return null;
        if (entry.isExpired()) {
            store.remove(key);
            return null;
        }
        return entry.value;
    }

    public boolean del(String key, boolean logToAof) {
        boolean removed = store.remove(key) != null;
        if (removed && logToAof) {
            appendAof("DEL " + key);
        }
        return removed;
    }

    public boolean exists(String key) {
        return get(key) != null;
    }

    public boolean expire(String key, long ttlSeconds, boolean logToAof) {
        ValueEntry entry = store.get(key);
        if (entry == null || entry.isExpired()) {
            store.remove(key);
            return false;
        }
        entry.expireAtMillis = System.currentTimeMillis() + (ttlSeconds * 1000L);
        if (logToAof) {
            appendAof("EXPIRE " + key + " " + ttlSeconds);
        }
        return true;
    }

    public long ttl(String key) {
        ValueEntry entry = store.get(key);
        if (entry == null || entry.isExpired()) {
            store.remove(key);
            return -2;
        }
        if (entry.expireAtMillis == -1) return -1;
        long remaining = (entry.expireAtMillis - System.currentTimeMillis()) / 1000L;
        return Math.max(0, remaining);
    }

    public Set<String> keys() {
        evictExpiredKeys();
        return new TreeSet<>(store.keySet());
    }

    private void evictExpiredKeys() {
        store.entrySet().removeIf(e -> e.getValue().isExpired());
    }

    private void appendAof(String command) {
        synchronized (aofLock) {
            try (BufferedWriter writer = Files.newBufferedWriter(aofPath,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
                writer.write(command);
                writer.newLine();
            } catch (IOException e) {
                System.err.println("AOF write error: " + e.getMessage());
            }
        }
    }

    private void loadFromAof() {
        if (!Files.exists(aofPath)) return;
        int count = 0;
        try (BufferedReader reader = Files.newBufferedReader(aofPath)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.trim().split("\\s+");
                if (parts.length >= 3 && parts[0].equalsIgnoreCase("SET")) {
                    long ttl = (parts.length == 5 && parts[3].equalsIgnoreCase("EX"))
                            ? Long.parseLong(parts[4]) : -1;
                    set(parts[1], parts[2], ttl, false);
                    count++;
                } else if (parts.length == 2 && parts[0].equalsIgnoreCase("DEL")) {
                    del(parts[1], false);
                } else if (parts.length == 3 && parts[0].equalsIgnoreCase("EXPIRE")) {
                    expire(parts[1], Long.parseLong(parts[2]), false);
                }
            }
            System.out.println("Loaded " + count + " operations from appendonly.aof");
        } catch (IOException | NumberFormatException e) {
            System.err.println("AOF replay warning: " + e.getMessage());
        }
    }

    public void shutdown() {
        cleaner.shutdownNow();
    }
}
