package com.example.response;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class Response {

    private int statusCode = StatusCode.OK.code();
    private String statusReason = StatusCode.OK.reason();
    private final Map<String, String> headers = new LinkedHashMap<>();
    private byte[] body = new byte[0];

    public Response status(StatusCode status) {
        this.statusCode = status.code();
        this.statusReason = status.reason();
        return this;
    }

    public Response status(int code) {
        return status(code, StatusCode.reasonFor(code));
    }

    public Response status(int code, String reason) {
        this.statusCode = code;
        this.statusReason = sanitizeHeaderValue(reason);
        return this;
    }

    public Response header(String name, String value) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("Header name cannot be empty");
        }
        String sanitizedName = sanitizeHeaderValue(name);
        String sanitizedValue = value == null ? "" : sanitizeHeaderValue(value);
        String existingKey = findHeaderKey(sanitizedName);
        if (existingKey != null) {
            headers.remove(existingKey);
        }
        headers.put(sanitizedName, sanitizedValue);
        return this;
    }

    public Response text(String content) {
        return stringBody(content, "text/plain; charset=utf-8");
    }

    public Response html(String content) {
        return stringBody(content, "text/html; charset=utf-8");
    }

    public Response json(String content) {
        return stringBody(content, "application/json; charset=utf-8");
    }

    public Response bytes(byte[] content, String contentType) {
        this.body = content == null ? new byte[0] : content;
        if (contentType != null && !contentType.isEmpty()) {
            header("Content-Type", contentType);
        }
        return this;
    }

    public Response redirect(String location) {
        return status(StatusCode.FOUND).header("Location", location);
    }

    public Response empty(StatusCode status) {
        status(status);
        this.body = new byte[0];
        return this;
    }

    public int statusCode() {
        return statusCode;
    }

    public Map<String, String> headers() {
        return Collections.unmodifiableMap(headers);
    }

    public byte[] body() {
        return body;
    }

    public void writeTo(OutputStream out) throws IOException {
        writeTo(out, true);
    }

    public void writeTo(OutputStream out, boolean includeBody) throws IOException {
        Map<String, String> outHeaders = new LinkedHashMap<>(headers);
        if (findHeaderKey(outHeaders, "Connection") == null) {
            outHeaders.put("Connection", "close");
        }
        if (statusCode != StatusCode.NO_CONTENT.code() && findHeaderKey(outHeaders, "Content-Length") == null) {
            outHeaders.put("Content-Length", String.valueOf(body.length));
        }

        StringBuilder sb = new StringBuilder();
        sb.append("HTTP/1.1 ")
          .append(statusCode)
          .append(' ')
          .append(statusReason)
          .append("\r\n");

        for (Map.Entry<String, String> entry : outHeaders.entrySet()) {
            sb.append(entry.getKey())
              .append(": ")
              .append(entry.getValue())
              .append("\r\n");
        }
        sb.append("\r\n");

        out.write(sb.toString().getBytes(StandardCharsets.ISO_8859_1));
        if (includeBody && body.length > 0 && statusCode != StatusCode.NO_CONTENT.code()) {
            out.write(body);
        }
        out.flush();
    }

    private Response stringBody(String content, String contentType) {
        byte[] bytes = content == null ? new byte[0] : content.getBytes(StandardCharsets.UTF_8);
        return bytes(bytes, contentType);
    }

    private String findHeaderKey(String name) {
        return findHeaderKey(headers, name);
    }

    private static String findHeaderKey(Map<String, String> map, String name) {
        for (String key : map.keySet()) {
            if (key.equalsIgnoreCase(name)) {
                return key;
            }
        }
        return null;
    }

    private static String sanitizeHeaderValue(String value) {
        if (value.indexOf('\r') >= 0 || value.indexOf('\n') >= 0) {
            throw new IllegalArgumentException("Header value cannot contain CR or LF");
        }
        return value;
    }
}
