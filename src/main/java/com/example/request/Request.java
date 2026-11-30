package com.example.request;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.InputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import com.example.headers.Headers;

public class Request {

    public RequestLine requestLine;
    public Headers headers;
    public byte[] body;
    public State state = State.INITIALIZED;
    private final Map<String, String> pathParams = new HashMap<>();
    private Map<String, String> cachedQueryParams;

    public Request(RequestLine requestLine) {
        this.requestLine = requestLine;
        this.state = State.DONE;
        this.headers = new Headers();
    }

    public Request() {
        this.headers = new Headers();
    }

    public static Request requestFromReader(InputStream reader) throws Exception {
        Request request = new Request();
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int bytesRead = 0;
        byte[] chunk = new byte[1024];

        while (request.state != State.DONE && (bytesRead = reader.read(chunk)) != -1) {
            buffer.write(chunk, 0, bytesRead);
            byte[] currData = buffer.toByteArray();

            int consumed = request.parse(currData);
            if (consumed > 0) {
                byte[] unparsedData = Arrays.copyOfRange(currData, consumed, currData.length);
                buffer.reset();
                buffer.write(unparsedData);
            }
        }

        if (request.state != State.DONE) {
            throw new EOFException("Incomplete HTTP request");
        }

        return request;
    }

    public int parse(byte[] data) throws Exception {
        int totalBytesParsed = 0;

        while (this.state != State.DONE) {
            byte[] remainingData = Arrays.copyOfRange(data, totalBytesParsed, data.length);
            int consumed = this.parseSingle(remainingData);

            if (consumed == 0) {
                break;
            }

            totalBytesParsed += consumed;
        }

        return totalBytesParsed;
    }

    private int parseSingle(byte[] data) throws Exception {
        if (this.state == State.INITIALIZED) {
            int endOfLine = -1;

            for (int i = 0; i < data.length - 1; i++) {
                if (data[i] == '\r' && data[i + 1] == '\n') {
                    endOfLine = i;
                    break;
                }
            }

            if (endOfLine == -1) {
                return 0;
            }

            String line = new String(data, 0, endOfLine, StandardCharsets.UTF_8);
            this.requestLine = parseRequestLine(line);
            this.state = State.PARSING_HEADERS;

            return endOfLine + 2;

        } else if (this.state == State.PARSING_HEADERS) {
            Headers.ParseResult result = headers.parse(data);

            if (!result.done()) {
                return 0;
            }

            if (result.bytesConsumed() == 2 && data[0] == '\r' && data[1] == '\n') {
                this.state = State.PARSING_BODY;
                return 2;
            }

            return result.bytesConsumed() + 2;

        } else if (this.state == State.PARSING_BODY) {
            String contentLengthStr = headers.get("content-length");

            if (contentLengthStr == null || contentLengthStr.isEmpty()) {
                this.state = State.DONE;
                return 0;
            }

            int contentLength;
            try {
                contentLength = Integer.parseInt(contentLengthStr);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Invalid Content-Length", e);
            }

            if (contentLength < 0) {
                throw new IllegalArgumentException("Negative Content-Length");
            }

            if (this.body == null) {
                this.body = data;
            } else {
                byte[] newBody = new byte[this.body.length + data.length];
                System.arraycopy(this.body, 0, newBody, 0, this.body.length);
                System.arraycopy(data, 0, newBody, this.body.length, data.length);
                this.body = newBody;
            }

            if (this.body.length > contentLength) {
                throw new IllegalArgumentException("Body length exceeds Content-Length");
            }

            if (this.body.length == contentLength) {
                this.state = State.DONE;
            }

            return data.length;
        }

        return 0;
    }

    private static RequestLine parseRequestLine(String requestLine) throws Exception {
        String[] parts = requestLine.split(" ");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Invalid request line");
        }
        String method = parts[0];
        if (method.isEmpty() || !method.equals(method.toUpperCase())) {
            throw new IllegalArgumentException("Invalid request line");
        }
        String endpoint = parts[1];
        if (endpoint.isEmpty() || endpoint.charAt(0) != '/') {
            throw new IllegalArgumentException("Invalid request line");
        }
        String[] versionParts = parts[2].split("/");
        if (versionParts.length != 2 || !versionParts[0].equals("HTTP") || !versionParts[1].equals("1.1")) {
            throw new IllegalArgumentException("Invalid request line");
        }
        return new RequestLine(method, endpoint, versionParts[1]);
    }

    public String method() {
        return requestLine != null ? requestLine.method : "";
    }

    public String target() {
        return requestLine != null ? requestLine.requestTarget : "";
    }

    public String path() {
        String target = target();
        int queryIdx = target.indexOf('?');
        return queryIdx >= 0 ? target.substring(0, queryIdx) : target;
    }

    public String query() {
        String target = target();
        int queryIdx = target.indexOf('?');
        return queryIdx >= 0 ? target.substring(queryIdx + 1) : "";
    }

    public Map<String, String> queryParams() {
        if (cachedQueryParams == null) {
            Map<String, String> params = new LinkedHashMap<>();
            String rawQuery = query();
            if (!rawQuery.isEmpty()) {
                for (String pair : rawQuery.split("&")) {
                    if (pair.isEmpty()) {
                        continue;
                    }
                    int eqIdx = pair.indexOf('=');
                    String rawKey = eqIdx >= 0 ? pair.substring(0, eqIdx) : pair;
                    String rawVal = eqIdx >= 0 ? pair.substring(eqIdx + 1) : "";
                    String key = URLDecoder.decode(rawKey, StandardCharsets.UTF_8);
                    String value = URLDecoder.decode(rawVal, StandardCharsets.UTF_8);
                    params.put(key, value);
                }
            }
            cachedQueryParams = Collections.unmodifiableMap(params);
        }
        return cachedQueryParams;
    }

    public String queryParam(String name) {
        return queryParams().get(name);
    }

    public void setPathParams(Map<String, String> params) {
        this.pathParams.clear();
        if (params != null) {
            this.pathParams.putAll(params);
        }
    }

    public Map<String, String> pathParams() {
        return Collections.unmodifiableMap(pathParams);
    }

    public String pathParam(String name) {
        return pathParams.get(name);
    }

    public String header(String name) {
        if (name == null || headers == null) {
            return null;
        }
        return headers.get(name.toLowerCase());
    }

    public String bodyAsString() {
        return body == null ? "" : new String(body, StandardCharsets.UTF_8);
    }
}
