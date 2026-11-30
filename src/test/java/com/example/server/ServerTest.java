package com.example.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.example.response.StatusCode;

class ServerTest {

    @Test
    void testRoutingAndMethods(@TempDir Path tempDir) throws Exception {
        Files.writeString(tempDir.resolve("index.html"), "<h1>Static Home</h1>");
        Files.writeString(tempDir.resolve("app.css"), "body { color: black; }");

        Router router = new Router()
                .get("/", (req, res) -> res.html("<h1>Hello</h1>"))
                .get("/users/:id", (req, res) -> res.json(
                        "{\"id\":\"" + req.pathParam("id") + "\",\"role\":\"" + req.queryParam("role") + "\"}"
                ))
                .post("/echo", (req, res) -> res.status(StatusCode.CREATED).text(req.bodyAsString()))
                .get("/boom", (req, res) -> {
                    throw new RuntimeException("unexpected");
                })
                .staticFiles("/static", tempDir);

        try (Server server = Server.serve(0, router)) {
            HttpClient client = HttpClient.newHttpClient();
            String baseUrl = "http://localhost:" + server.port();

            HttpResponse<String> home = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertEquals(200, home.statusCode());
            assertEquals("<h1>Hello</h1>", home.body());
            assertTrue(home.headers().firstValue("Content-Type").orElse("").startsWith("text/html"));

            HttpResponse<String> user = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/users/42?role=admin")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertEquals(200, user.statusCode());
            assertEquals("{\"id\":\"42\",\"role\":\"admin\"}", user.body());

            HttpResponse<String> echo = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/echo"))
                            .POST(HttpRequest.BodyPublishers.ofString("test payload"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertEquals(201, echo.statusCode());
            assertEquals("test payload", echo.body());

            HttpResponse<String> head = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/"))
                            .method("HEAD", HttpRequest.BodyPublishers.noBody())
                            .build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertEquals(200, head.statusCode());
            assertEquals("", head.body());
            assertEquals("14", head.headers().firstValue("Content-Length").orElse(""));

            HttpResponse<String> notFound = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/missing")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertEquals(404, notFound.statusCode());

            HttpResponse<String> methodNotAllowed = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/echo")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertEquals(405, methodNotAllowed.statusCode());
            assertTrue(methodNotAllowed.headers().firstValue("Allow").orElse("").contains("POST"));

            HttpResponse<String> serverError = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/boom")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertEquals(500, serverError.statusCode());

            HttpResponse<String> staticCss = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/static/app.css")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertEquals(200, staticCss.statusCode());
            assertEquals("body { color: black; }", staticCss.body());
            assertTrue(staticCss.headers().firstValue("Content-Type").orElse("").startsWith("text/css"));

            HttpResponse<String> staticIndex = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/static")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertEquals(200, staticIndex.statusCode());
            assertEquals("<h1>Static Home</h1>", staticIndex.body());

            try (Socket raw = new Socket("localhost", server.port())) {
                OutputStream out = raw.getOutputStream();
                out.write("GET /static/../pom.xml HTTP/1.1\r\nHost: localhost\r\n\r\n"
                        .getBytes(StandardCharsets.US_ASCII));
                out.flush();
                BufferedReader in = new BufferedReader(new InputStreamReader(raw.getInputStream()));
                String statusLine = in.readLine();
                assertTrue(statusLine.startsWith("HTTP/1.1 403"));
            }

            try (Socket raw = new Socket("localhost", server.port())) {
                OutputStream out = raw.getOutputStream();
                out.write("BADREQUEST\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
                out.flush();
                BufferedReader in = new BufferedReader(new InputStreamReader(raw.getInputStream()));
                String statusLine = in.readLine();
                assertTrue(statusLine.startsWith("HTTP/1.1 400"));
            }
        }
    }
}
