package com.miniredis;

import com.miniredis.server.RedisServer;

public class Main {
    public static void main(String[] args) {
        int port = 6379;
        int maxThreads = 16;
        RedisServer server = new RedisServer(port, maxThreads);
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
        server.start();
    }
}
