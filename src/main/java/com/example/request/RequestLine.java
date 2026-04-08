package com.example.request;


public class RequestLine{

	public String httpVersion;
	public String requestTarget;
	public String method;


	public RequestLine(String method, String requestTarget, String httpVersion){
		this.method = method;
		this.requestTarget = requestTarget;
		this.httpVersion = httpVersion;
	}
}
