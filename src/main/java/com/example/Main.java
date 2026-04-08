package com.example; 

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class Main {
    private static final String EOF = new String("EOF");

    public static void main(String[] args) {
        try (ServerSocket server = new ServerSocket(42069)) {
            while(true){
                try(Socket socket = server.accept()){
                    System.out.println("New connection");
                    InputStream input = new BufferedInputStream(socket.getInputStream());
                    BlockingQueue<String> idk = getLinesQueue(input);
                    while (true) {
                        String x = idk.take();
                        if (x == EOF) break;
                        System.out.println(x);
                    }
                    System.out.println("Connection closed");
                }catch(Exception e){
                    System.err.println(e.getMessage());
                }
            }

            

        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
    }


    public static BlockingQueue<String> getLinesQueue(InputStream in) {
        BlockingQueue<String> data = new LinkedBlockingQueue<>();

        Thread reader = new Thread(() -> {
            try {
                byte[] buffer = new byte[8];
                int i;
                String currentLine = "";

                while ((i = in.read(buffer)) != -1) {
                    String chunk = new String(buffer, 0, i);
                    String[] parts = chunk.split("\n", -1);
                    
                    if (parts.length == 1) {
                        currentLine = currentLine + parts[0];
                    } else if (parts.length > 1) {
                        for (int j = 0; j < parts.length - 1; j++) {
                            currentLine = currentLine + parts[j];
                            data.add(currentLine);
                            currentLine = "";
                        }
                        currentLine = currentLine + parts[parts.length - 1];
                    }
                }   
                if (!currentLine.isEmpty()) {
                    data.add(currentLine);
                }
            } catch (IOException e) {
                System.err.println(e.getMessage());         
            } finally {
                data.add(EOF);
            }
        });
        reader.start();
        return data;
    }
}
