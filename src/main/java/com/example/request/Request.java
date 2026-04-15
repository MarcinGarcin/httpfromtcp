package com.example.request;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;


public class Request{

	public RequestLine requestLine;
	public Map<String, String> headers;
	public byte[] body;	
	public State state = State.INITIALIZED;

	public Request(RequestLine requestLine){
		this.requestLine = requestLine;
		this.state = State.DONE;
	}
	public Request(){}
	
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

	private int parse(byte[] data)throws Exception{
		if(this.state == State.DONE){
			return 0;
		}
		int endOfLine = -1;

		for(int i = 0; i < data.length -1; i++){
			if(data[i]=='\r'&& data[i+1]=='\n'){
				endOfLine = i;
				break;
			}
		}
		if(endOfLine==-1){
			return 0;
		}
		String line = new String(data, 0, endOfLine, StandardCharsets.UTF_8);
		state = State.DONE;
		this.requestLine = parseRequestLine(line);
		return endOfLine + 2;

	}
	
	private static RequestLine parseRequestLine(String requestLine)throws Exception{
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
		System.out.printf("Request line \n - Method: %s \n - Target: %s \n - Version: %s", method, endpoint, protocol);
		return new RequestLine(method, endpoint, protocol);
	}

}
	
