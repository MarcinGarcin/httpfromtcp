package com.example.request;

import java.util.Map;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
public class Request{

	public RequestLine requestLine;
	public Map<String, String> headers;
	public byte[] body;	

	public Request(RequestLine requestLine){
		this.requestLine = requestLine;

	}
	public static Request requestFromReader(InputStream reader) throws Exception{
 		byte[] bytes = reader.readAllBytes();
       		String request = new String(bytes, StandardCharsets.UTF_8);	
		String[] lines = request.split("\r\n");
		RequestLine parsedLine = parseRequestLine(lines[0]);
		return new Request(parsedLine);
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
		return new RequestLine(method, endpoint, protocol);
	}

}
	
