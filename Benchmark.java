package com.miniredis.client;

import java.io.*;
import java.net.Socket;

public class Benchmark {
    public static void main(String[] args) throws IOException {
        int totalRequests = 10_000;
        long start = System.currentTimeMillis();

        try (
            Socket socket = new Socket("127.0.0.1", 6379);
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))
        ) {
            for (int i = 0; i < totalRequests; i++) {
                out.println("SET key" + i + " value" + i);
                in.readLine();
            }
            for (int i = 0; i < totalRequests; i++) {
                out.println("GET key" + i);
                in.readLine();
            }
        }

        long elapsedMs = System.currentTimeMillis() - start;
        int totalOps = totalRequests * 2;
        double opsPerSec = (totalOps / (elapsedMs / 1000.0));

        System.out.printf("Completed %d operations in %d ms (%.0f ops/sec)%n",
                totalOps, elapsedMs, opsPerSec);
    }
}
