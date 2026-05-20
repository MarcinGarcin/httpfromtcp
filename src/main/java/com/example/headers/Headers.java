package com.example.headers;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.stream.Collectors;


public class Headers {

    public HashMap<String, String> headersMap;
    public record ParseResult(int bytesConsumed, boolean done) {}

    public Headers(){
        this.headersMap = new HashMap<>();
    }

    public void put(String key, String value){
        headersMap.put(key, value);
    }

    public String get(String key){
        return headersMap.get(key);
    }

    public String getFormattedHeaders(){
        try{
            String formatedHeaders = headersMap.entrySet().stream()
            .map(e -> "- " + e.getKey() + ": " + e.getValue())
            .collect(Collectors.joining("\n"));
            return formatedHeaders;
        } 
        catch (Exception e) {
            e.printStackTrace(); // instead of just e.getMessage()
        }
        return null;
        
    }

    public ParseResult parse(byte[] data) throws IllegalArgumentException {
        if(data.length < 2){
            return new ParseResult(0, false);
        }

        if (data[0] == '\r' && data[1] == '\n') {
            return new ParseResult(2, true);
        }

        int CRLFIndex = -1;

        for (int i = 0; i < data.length - 1; i++) {
            if (data[i] == '\r' && data[i + 1] == '\n') {
                CRLFIndex = i;
                break;
            }
        }
        
        if(CRLFIndex == -1){
            return new ParseResult(0, false);
        }

        int colonIndex = -1;

        for (int i = 0; i < CRLFIndex; i++) {
            if(data[i] == ':'){
                colonIndex = i;
                break;
            }
        }
        
        if(colonIndex == -1){
            throw new IllegalArgumentException();
        }

        if(colonIndex > 0 && data[colonIndex - 1] == ' '){
            throw new IllegalArgumentException();
        }

        for(int i = 0; i < colonIndex; i++){
            byte b = data[i];
            boolean isUpperCase = b >= 'A' && b <= 'Z';
            boolean isLowerCase = b >= 'a' && b <= 'z';
            boolean isDigit     = b >= '0' && b <= '9';
            boolean isSpecial   = b == '!' || b == '#' || b == '$' || b == '%' || b == '&' || 
                                  b == '\'' || b == '*' || b == '+' || b == '-' || b == '.' || 
                                  b == '^' || b == '_' || b == '`' || b == '|' || b == '~';

            if (!isUpperCase && !isLowerCase && !isDigit && !isSpecial) {
                throw new IllegalArgumentException();
            }
        }

        String key = new String(data, 0, colonIndex, StandardCharsets.UTF_8);
        String value = new String(data, colonIndex + 1, CRLFIndex - (colonIndex + 1), StandardCharsets.UTF_8).trim();

        String lowerKey = key.toLowerCase();
        String tmp = this.get(lowerKey);

        if (tmp != null && !tmp.isEmpty()) {
            this.put(lowerKey, tmp + ", " + value);
        } else { 
            this.put(lowerKey, value);
        }

        return new ParseResult(CRLFIndex, true);
    }
}