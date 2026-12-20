package com.miniredis.server;

import com.miniredis.store.DataStore;
import java.util.Set;

public class CommandParser {
    private final DataStore dataStore;

    public CommandParser(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    public String execute(String rawInput) {
        if (rawInput == null || rawInput.isBlank()) return "";
        String[] parts = rawInput.trim().split("\\s+");
        String cmd = parts[0].toUpperCase();

        try {
            return switch (cmd) {
                case "PING" -> (parts.length > 1) ? parts[1] : "PONG";

                case "SET" -> {
                    if (parts.length < 3) yield "ERR usage: SET key value [EX seconds]";
                    long ttl = -1;
                    if (parts.length == 5 && parts[3].equalsIgnoreCase("EX")) {
                        ttl = Long.parseLong(parts[4]);
                    }
                    dataStore.set(parts[1], parts[2], ttl, true);
                    yield "OK";
                }

                case "GET" -> {
                    if (parts.length != 2) yield "ERR usage: GET key";
                    String val = dataStore.get(parts[1]);
                    yield (val != null) ? "\"" + val + "\"" : "(nil)";
                }

                case "DEL" -> {
                    if (parts.length != 2) yield "ERR usage: DEL key";
                    yield dataStore.del(parts[1], true) ? "(integer) 1" : "(integer) 0";
                }

                case "EXISTS" -> {
                    if (parts.length != 2) yield "ERR usage: EXISTS key";
                    yield dataStore.exists(parts[1]) ? "(integer) 1" : "(integer) 0";
                }

                case "EXPIRE" -> {
                    if (parts.length != 3) yield "ERR usage: EXPIRE key seconds";
                    long seconds = Long.parseLong(parts[2]);
                    yield dataStore.expire(parts[1], seconds, true) ? "(integer) 1" : "(integer) 0";
                }

                case "TTL" -> {
                    if (parts.length != 2) yield "ERR usage: TTL key";
                    yield "(integer) " + dataStore.ttl(parts[1]);
                }

                case "KEYS" -> {
                    Set<String> keys = dataStore.keys();
                    yield keys.isEmpty() ? "(empty list)" : String.join(", ", keys);
                }

                default -> "ERR unknown command '" + cmd + "'";
            };
        } catch (NumberFormatException e) {
            return "ERR value is not an integer";
        }
    }
}
