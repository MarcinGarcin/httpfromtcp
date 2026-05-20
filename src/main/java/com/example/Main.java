package com.example; 

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import com.example.request.Request;

public class Main {

    public static void main(String[] args) {
        try (ServerSocket server = new ServerSocket(42069)) {
            while(true){
                try(Socket socket = server.accept()){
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
                                        new String(request.body, StandardCharsets.UTF_8)
                                    ));

                    System.out.println("Connection closed");
                }catch(Exception e){
                    System.err.println(e.getMessage());
                }
            }

        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
    }
}