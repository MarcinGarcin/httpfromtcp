package com.example.server;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import com.example.request.Request;

public class Server implements AutoCloseable{
    
    private final AtomicBoolean isClosed;
    private final ServerSocket serverSocket;
    private final Thread listenerThread;
    private final ThreadPoolExecutor requestsExecutor;

    private Server(ServerSocket socket){
        this.serverSocket = socket;
        this.isClosed = new AtomicBoolean(false);
        this.requestsExecutor = (ThreadPoolExecutor) Executors.newFixedThreadPool(10);

        this.listenerThread = new Thread(() -> this.listen());
        this.listenerThread.start();
    }

    public static Server serve(int portNumber)throws Exception{
        ServerSocket socket = new ServerSocket(portNumber);
        return new Server(socket);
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

    private void handle(Socket socket){
        try(socket){
            System.out.println("New connection");
            InputStream input = new BufferedInputStream(socket.getInputStream());
            Request request = Request.requestFromReader(input);
            System.out.print("""
                            Request line:
                            - Method: %s
                            - Target: %s
                            - Version: %s
                            Headers:
                            %s
                            Body:
                            %s
                            """.formatted(
                    request.requestLine.method,
                    request.requestLine.requestTarget,
                    request.requestLine.httpVersion,
                    request.headers.getFormattedHeaders(),
                    request.body != null ? new String(request.body, StandardCharsets.UTF_8) : ""
            ));

            String response = "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: text/plain\r\n" +
                    "Content-Length: 13\r\n" +
                    "\r\n" +
                    "Hello World!";
            OutputStream output = socket.getOutputStream();
            output.write(response.getBytes(StandardCharsets.UTF_8));
            output.flush();
            System.out.println("Connection closed");
        }catch(Exception e){
            System.err.println(e.getMessage());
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
            }catch(Exception e){

            }
        }
    }
}