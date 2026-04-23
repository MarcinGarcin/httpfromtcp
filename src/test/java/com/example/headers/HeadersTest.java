package com.example.headers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.example.ChunkInputStream;
import com.example.headers.Headers.ParseResult;
import com.example.request.Request;

class HeadersTest {

    @Test
    void validSingleHeader() {
        Headers headers = new Headers();
        byte[] data = "Host: localhost:42069\r\n\r\n".getBytes();
        
        ParseResult result = headers.parse(data);
        
        assertNotNull(headers);
        assertEquals("localhost:42069", headers.get("host"));
        assertEquals(21, result.bytesConsumed());
        assertTrue(result.done());
    }
    @Test
    void invalidCharactersInHeader() {
        Headers headers = new Headers();
        byte[] data = "H/st: localhost:42069\r\n\r\n".getBytes();
        
        assertThrows(IllegalArgumentException.class, () -> {
            headers.parse(data);
        });
    }

    @Test
    void alreadyCreatedKeyValue(){
        Headers headers = new Headers();
        headers.put("host", "127.0.0.1:8080");
        
        byte[] data = "Host: localhost:42069\r\n\r\n".getBytes();
        
        ParseResult result = headers.parse(data);
        
        assertNotNull(headers);
        assertEquals("127.0.0.1:8080, localhost:42069", headers.get("host"));
        assertEquals(21, result.bytesConsumed());
        assertTrue(result.done());
    }

    @Test
    void invalidSpacingHeader() {
        Headers headers = new Headers();
        byte[] data = "       Host : localhost:42069       \r\n\r\n".getBytes();
        
        assertThrows(IllegalArgumentException.class, () -> {
            headers.parse(data);
        });
    }
    @Test
    void endOfHeaders() {
        Headers headers = new Headers();
        byte[] data = "\r\n".getBytes();
        
        ParseResult result = headers.parse(data);
        
        assertEquals(2, result.bytesConsumed());
        assertTrue(result.done());
    }

    @Test
    void incompleteHeaderMissingCRLF() {
        Headers headers = new Headers();
        byte[] data = "Host: localhost:42069".getBytes();
        
        ParseResult result = headers.parse(data);
        
        assertEquals(0, result.bytesConsumed());
        assertFalse(result.done());
    }

    @Test
    void missingColonThrowsException() {
        Headers headers = new Headers();
        byte[] data = "Host localhost:42069\r\n".getBytes();
        
        assertThrows(IllegalArgumentException.class, () -> {
            headers.parse(data);
        });
    }

    @Test
    void spaceBeforeColonThrowsException() {
        Headers headers = new Headers();
        byte[] data = "Host : localhost:42069\r\n".getBytes();
        
        assertThrows(IllegalArgumentException.class, () -> {
            headers.parse(data);
        });
    }

    @Test
    void trimsWhitespaceFromValue() {
        Headers headers = new Headers();
        byte[] data = "Host:    localhost:42069    \r\n".getBytes();
        
        ParseResult result = headers.parse(data);
        
        assertEquals("localhost:42069", headers.get("host"));
        assertEquals(28, result.bytesConsumed());
        assertTrue(result.done());
    }

    @Test
    void emptyValue() {
        Headers headers = new Headers();
        byte[] data = "X-Custom-Header: \r\n".getBytes();
        
        ParseResult result = headers.parse(data);
        
        assertEquals("", headers.get("x-custom-header"));
        assertEquals(17, result.bytesConsumed());
        assertTrue(result.done());
    }

    @Test
    void notEnoughData() {
        Headers headers = new Headers();
        byte[] data = "H".getBytes();
        
        ParseResult result = headers.parse(data);
        
        assertEquals(0, result.bytesConsumed());
        assertFalse(result.done());
    }
    @Test
    void testStandardHeaders() throws Exception {
        ChunkInputStream reader = new ChunkInputStream(
            "GET / HTTP/1.1\r\nHost: localhost:42069\r\nUser-Agent: curl/7.81.0\r\nAccept: */*\r\n\r\n",
            3
        );
        
        Request r = Request.requestFromReader(reader);
        
        assertNotNull(r);
        assertNotNull(r.headers);
        assertEquals("localhost:42069", r.headers.get("host"));
        assertEquals("curl/7.81.0", r.headers.get("user-agent"));
        assertEquals("*/*", r.headers.get("accept"));
    }

    @Test
    void testMalformedHeader() {
        ChunkInputStream reader = new ChunkInputStream(
            "GET / HTTP/1.1\r\nHost localhost:42069\r\n\r\n",
            3
        );
        
        assertThrows(Exception.class, () -> {
            Request.requestFromReader(reader);
        });
    }
}