package com.example.server;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import com.example.request.Request;
import com.example.response.Response;
import com.example.response.StatusCode;

public class Server implements AutoCloseable {

    private static final int DEFAULT_READ_TIMEOUT_MS = 10_000;
    private static final int THREAD_POOL_SIZE = 16;

    private final AtomicBoolean isClosed;
    private final ServerSocket serverSocket;
    private final Thread listenerThread;
    private final ThreadPoolExecutor requestsExecutor;
    private final Handler handler;

    private Server(ServerSocket socket, Handler handler) {
        this.serverSocket = socket;
        this.handler = handler;
        this.isClosed = new AtomicBoolean(false);
        this.requestsExecutor = (ThreadPoolExecutor) Executors.newFixedThreadPool(THREAD_POOL_SIZE);

        this.listenerThread = new Thread(this::listen);
        this.listenerThread.start();
    }

    public static Server serve(int portNumber) throws Exception {
        return serve(portNumber, (req, res) -> res.status(StatusCode.OK).text("Hello World!"));
    }

    public static Server serve(int portNumber, Handler handler) throws Exception {
        if (handler == null) {
            throw new IllegalArgumentException("Handler cannot be null");
        }
        ServerSocket socket = new ServerSocket(portNumber);
        return new Server(socket, handler);
    }

    public int port() {
        return serverSocket.getLocalPort();
    }

    private void listen() {
        while (!isClosed.get()) {
            try {
                Socket socket = serverSocket.accept();
                requestsExecutor.submit(() -> this.handle(socket));
            } catch (Exception e) {
                if (!isClosed.get()) {
                    System.err.println(e.getMessage());
                }
            }
        }
    }

    private void handle(Socket socket) {
        try (socket) {
            socket.setSoTimeout(DEFAULT_READ_TIMEOUT_MS);
            InputStream input = new BufferedInputStream(socket.getInputStream());
            OutputStream output = socket.getOutputStream();

            Request request;
            try {
                request = Request.requestFromReader(input);
            } catch (SocketTimeoutException e) {
                sendError(output, StatusCode.REQUEST_TIMEOUT, "Request Timeout");
                return;
            } catch (Exception e) {
                sendError(output, StatusCode.BAD_REQUEST, "Bad Request");
                return;
            }

            Response response = new Response();
            try {
                handler.handle(request, response);
            } catch (Exception e) {
                System.err.println(e.getMessage());
                sendError(output, StatusCode.INTERNAL_SERVER_ERROR, "Internal Server Error");
                return;
            }

            boolean includeBody = !"HEAD".equalsIgnoreCase(request.method());
            response.writeTo(output, includeBody);
        } catch (IOException e) {
            if (!isClosed.get()) {
                System.err.println(e.getMessage());
            }
        }
    }

    private static void sendError(OutputStream output, StatusCode status, String message) {
        try {
            new Response().status(status).text(message).writeTo(output);
        } catch (IOException ignored) {
        }
    }

    @Override
    public void close() throws Exception {
        if (isClosed.compareAndSet(false, true)) {
            serverSocket.close();
            listenerThread.interrupt();

            requestsExecutor.shutdown();
            try {
                if (!requestsExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                    requestsExecutor.shutdownNow();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                requestsExecutor.shutdownNow();
            }
        }
    }
}
