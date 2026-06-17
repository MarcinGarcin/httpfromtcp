package com.example;

import java.util.concurrent.CountDownLatch;
import com.example.server.Server;

public class Main {
    private static final int PORT = 42069;

    public static void main(String[] args) {
        try {
            Server server = Server.serve(PORT);
            System.out.println("Server started on port " + PORT);

            CountDownLatch shutdownLatch = new CountDownLatch(1);
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    server.close();
                    System.out.println("Server gracefully stopped");
                } catch (Exception e) {
                    System.err.println(e.getMessage());
                }
                shutdownLatch.countDown();
            }));

            shutdownLatch.await();
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
    }
}