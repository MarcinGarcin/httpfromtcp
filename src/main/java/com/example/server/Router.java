package com.example.server;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.example.request.Request;
import com.example.response.Response;
import com.example.response.StatusCode;

public class Router implements Handler {

    private record Route(String method, String[] segments, Handler handler) {}

    private record StaticMount(String prefix, Path directory) {}

    private final List<Route> routes = new ArrayList<>();
    private final List<StaticMount> staticMounts = new ArrayList<>();
    private Handler notFoundHandler = (req, res) -> res.status(StatusCode.NOT_FOUND).text("Not Found");

    public Router route(String method, String path, Handler handler) {
        if (method == null || method.isEmpty() || path == null || handler == null) {
            throw new IllegalArgumentException("Method, path, and handler are required");
        }
        routes.add(new Route(method.toUpperCase(), splitPath(path), handler));
        return this;
    }

    public Router get(String path, Handler handler) {
        return route("GET", path, handler);
    }

    public Router post(String path, Handler handler) {
        return route("POST", path, handler);
    }

    public Router put(String path, Handler handler) {
        return route("PUT", path, handler);
    }

    public Router delete(String path, Handler handler) {
        return route("DELETE", path, handler);
    }

    public Router patch(String path, Handler handler) {
        return route("PATCH", path, handler);
    }

    public Router staticFiles(String urlPrefix, Path directory) {
        String normalizedPrefix = normalizePrefix(urlPrefix);
        staticMounts.add(new StaticMount(normalizedPrefix, directory.toAbsolutePath().normalize()));
        return this;
    }

    public Router notFound(Handler handler) {
        if (handler != null) {
            this.notFoundHandler = handler;
        }
        return this;
    }

    @Override
    public void handle(Request request, Response response) throws Exception {
        String method = request.method().toUpperCase();
        String path = request.path();
        String[] requestSegments = splitPath(path);

        Set<String> allowedMethods = new LinkedHashSet<>();

        for (Route route : routes) {
            Map<String, String> params = match(route.segments(), requestSegments);
            if (params != null) {
                allowedMethods.add(route.method());
                if (route.method().equals(method)) {
                    request.setPathParams(params);
                    route.handler().handle(request, response);
                    return;
                }
            }
        }

        if ("HEAD".equals(method)) {
            for (Route route : routes) {
                if ("GET".equals(route.method())) {
                    Map<String, String> params = match(route.segments(), requestSegments);
                    if (params != null) {
                        request.setPathParams(params);
                        route.handler().handle(request, response);
                        return;
                    }
                }
            }
        }

        if (!allowedMethods.isEmpty()) {
            if (allowedMethods.contains("GET")) {
                allowedMethods.add("HEAD");
            }
            response.status(StatusCode.METHOD_NOT_ALLOWED)
                    .header("Allow", String.join(", ", allowedMethods))
                    .text("Method Not Allowed");
            return;
        }

        if (("GET".equals(method) || "HEAD".equals(method)) && tryServeStatic(path, response)) {
            return;
        }

        notFoundHandler.handle(request, response);
    }

    private boolean tryServeStatic(String requestPath, Response response) throws IOException {
        for (StaticMount mount : staticMounts) {
            String prefix = mount.prefix();
            if (!requestPath.equals(prefix) && !requestPath.startsWith(prefix.equals("/") ? "/" : prefix + "/")) {
                continue;
            }

            String relative = prefix.equals("/") ? requestPath.substring(1) : requestPath.substring(prefix.length());
            if (relative.startsWith("/")) {
                relative = relative.substring(1);
            }
            String decodedRelative = URLDecoder.decode(relative, StandardCharsets.UTF_8);
            if (decodedRelative.isEmpty()) {
                decodedRelative = "index.html";
            }

            Path candidate = mount.directory().resolve(decodedRelative).normalize();
            if (!candidate.startsWith(mount.directory())) {
                response.status(StatusCode.FORBIDDEN).text("Forbidden");
                return true;
            }

            if (Files.isDirectory(candidate)) {
                candidate = candidate.resolve("index.html").normalize();
            }

            if (!Files.exists(candidate) || !Files.isRegularFile(candidate)) {
                continue;
            }

            byte[] content = Files.readAllBytes(candidate);
            response.status(StatusCode.OK).bytes(content, contentTypeFor(candidate));
            return true;
        }
        return false;
    }

    private static String contentTypeFor(Path file) {
        String name = file.getFileName().toString().toLowerCase();
        if (name.endsWith(".html") || name.endsWith(".htm")) {
            return "text/html; charset=utf-8";
        }
        if (name.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (name.endsWith(".js")) {
            return "application/javascript; charset=utf-8";
        }
        if (name.endsWith(".json")) {
            return "application/json; charset=utf-8";
        }
        if (name.endsWith(".txt")) {
            return "text/plain; charset=utf-8";
        }
        if (name.endsWith(".svg")) {
            return "image/svg+xml";
        }
        if (name.endsWith(".png")) {
            return "image/png";
        }
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (name.endsWith(".gif")) {
            return "image/gif";
        }
        if (name.endsWith(".ico")) {
            return "image/x-icon";
        }
        return "application/octet-stream";
    }

    private static String normalizePrefix(String prefix) {
        if (prefix == null || prefix.isEmpty() || prefix.equals("/")) {
            return "/";
        }
        String normalized = prefix.startsWith("/") ? prefix : "/" + prefix;
        while (normalized.length() > 1 && normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private static String[] splitPath(String path) {
        if (path == null || path.isEmpty() || path.equals("/")) {
            return new String[0];
        }
        String trimmed = path.startsWith("/") ? path.substring(1) : path;
        if (trimmed.endsWith("/") && trimmed.length() > 0) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        if (trimmed.isEmpty()) {
            return new String[0];
        }
        return trimmed.split("/");
    }

    private static Map<String, String> match(String[] patternSegments, String[] requestSegments) {
        if (patternSegments.length != requestSegments.length) {
            return null;
        }
        Map<String, String> params = new LinkedHashMap<>();
        for (int i = 0; i < patternSegments.length; i++) {
            String pattern = patternSegments[i];
            String actual = requestSegments[i];
            if (pattern.startsWith(":") && pattern.length() > 1) {
                params.put(pattern.substring(1), URLDecoder.decode(actual, StandardCharsets.UTF_8));
            } else if (!pattern.equals(actual)) {
                return null;
            }
        }
        return params;
    }
}
