package com.example;

import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;

import com.example.response.StatusCode;
import com.example.server.Router;
import com.example.server.Server;

public class Main {
    private static final int PORT = 42069;

    public static void main(String[] args) {
        Router router = new Router()
                .get("/", (req, res) -> res.html("""
                        <!doctype html>
                        <html lang="en">
                        <head><meta charset="utf-8"><title>httpfromtcp</title></head>
                        <body>
                        <h1>httpfromtcp</h1>
                        <ul>
                        <li><a href="/api/health">/api/health</a></li>
                        <li><a href="/api/hello/world">/api/hello/world</a></li>
                        </ul>
                        </body>
                        </html>
                        """))
                .get("/api/health", (req, res) -> res.json("{\"status\":\"ok\"}"))
                .get("/api/hello/:name", (req, res) -> {
                    String name = escapeJson(req.pathParam("name"));
                    String greeting = req.queryParam("greeting");
                    String msg = (greeting != null && !greeting.isEmpty() ? escapeJson(greeting) : "Hello")
                            + ", " + name + "!";
                    res.json("{\"message\":\"" + msg + "\"}");
                })
                .post("/api/echo", (req, res) -> {
                    String contentType = req.header("content-type");
                    if (contentType != null && contentType.contains("application/json")) {
                        res.status(StatusCode.OK).json(req.bodyAsString());
                    } else {
                        res.status(StatusCode.OK).text(req.bodyAsString());
                    }
                })
                .staticFiles("/static", Path.of("public"));

        try {
            Server server = Server.serve(PORT, router);
            System.out.println("Server started on port " + server.port());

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

    private static String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
    }
}
