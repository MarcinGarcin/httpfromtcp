package com.example.server;

import com.example.request.Request;
import com.example.response.Response;

@FunctionalInterface
public interface Handler {
    void handle(Request request, Response response) throws Exception;
}
