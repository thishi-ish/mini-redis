package com.miniredis.server;

import com.miniredis.store.DataStore;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;

public class RedisServer {
    private final int port;
    private final DataStore dataStore;
    private final CommandParser parser;
    private final ExecutorService threadPool;
    private volatile boolean running = true;

    public RedisServer(int port, int maxThreads) {
        this.port = port;
        this.dataStore = new DataStore(true);
        this.parser = new CommandParser(dataStore);
        this.threadPool = Executors.newFixedThreadPool(maxThreads);
    }

    public void start() {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Mini-Redis server listening on port " + port + "...");
            while (running) {
                Socket clientSocket = serverSocket.accept();
                threadPool.submit(() -> handleClient(clientSocket));
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        } finally {
            stop();
        }
    }

    private void handleClient(Socket socket) {
        try (
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true)
        ) {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.equalsIgnoreCase("QUIT")) {
                    out.println("BYE");
                    break;
                }
                String response = parser.execute(line);
                if (!response.isEmpty()) {
                    out.println(response);
                }
            }
        } catch (IOException ignored) {
        }
    }

    public void stop() {
        running = false;
        threadPool.shutdown();
        dataStore.shutdown();
    }
}
