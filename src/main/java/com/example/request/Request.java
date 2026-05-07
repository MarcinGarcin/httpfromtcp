package com.example.request;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import com.example.headers.Headers;

public class Request{

    public RequestLine requestLine;
    public Headers headers;
    public byte[] body; 
    public State state = State.INITIALIZED;
    

    public Request(RequestLine requestLine){
        this.requestLine = requestLine;
        this.state = State.DONE;
        this.headers = new Headers();
    }
    
    public Request(){
        this.headers = new Headers();
    }
    
    public static Request requestFromReader(InputStream reader) throws Exception{
        Request request = new Request();
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int bytesRead = 0;
        byte[] chunk = new byte[8];
        
        while(request.state != State.DONE && (bytesRead = reader.read(chunk)) != -1){
            buffer.write(chunk, 0, bytesRead);
            byte[] currData = buffer.toByteArray();
            
            int consumed = request.parse(currData);
            if(consumed > 0){
                byte[] unparsedData = Arrays.copyOfRange(currData, consumed, currData.length);
                buffer.reset();
                buffer.write(unparsedData);
            }
        }
        return request;
    }

    public int parse(byte[] data) throws Exception{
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

            for(int i = 0; i < data.length -1; i++){
                if(data[i]=='\r'&& data[i+1]=='\n'){
                    endOfLine = i;
                    break;
                }
            }
            
            if(endOfLine == -1){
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
                this.state = State.PARSING_HEADERS;
                return 2;
            }
            
            return result.bytesConsumed() + 2;

        }else if(this.state == State.PARSING_BODY){
            String contentLengthStr = headers.get("content-length");
            
            if (contentLengthStr == null || contentLengthStr.isEmpty()) {
                this.state = State.DONE;
                return 0;
            }

            if(this.body == null){
                this.body = data;
            } else {
                byte[] newBody = new byte[this.body.length + data.length];
                System.arraycopy(this.body, 0, newBody, 0, this.body.length);
                System.arraycopy(data, 0, newBody, this.body.length, data.length);
                this.body = newBody;
            }
            
            int contentLength = Integer.parseInt(contentLengthStr);

            if(this.body.length > contentLength){
                throw new Exception("Body length exceeds Content-Length");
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
        if(parts.length != 3){
            throw new Exception("Invalid request line");
        }
        String method = parts[0];
        if(!method.equals(method.toUpperCase())){
            throw new Exception("Invalid request line");
        }
        String endpoint = parts[1];
        if(endpoint.charAt(0) != '/'){
            throw new Exception("Invalid request line");
        } 
        String protocol = parts[2].split("/")[1];
        if(!protocol.equals("1.1")){
            throw new Exception("Invalid request line");
        }
        System.out.printf("Request line \n - Method: %s \n - Target: %s \n - Version: %s\n", method, endpoint, protocol);
        return new RequestLine(method, endpoint, protocol);
    }
}