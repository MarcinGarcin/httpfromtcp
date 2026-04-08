package com.example; 

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import com.example.request.Request;

public class Main {
    private static final String EOF = new String("EOF");

    public static void main(String[] args) {
        try (ServerSocket server = new ServerSocket(42069)) {
            while(true){
                try(Socket socket = server.accept()){
                    System.out.println("New connection");
                    InputStream input = new BufferedInputStream(socket.getInputStream());
                    Request request = Request.requestFromReader(input);
		    System.out.println(request.requestLine.method);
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
