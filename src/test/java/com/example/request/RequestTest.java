package com.example.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.Test;

import com.example.ChunkInputStream;
class RequestTest {

    @Test
    void testGoodGetRequestLine() throws Exception {
        ChunkInputStream reader = new ChunkInputStream(
            "GET / HTTP/1.1\r\nHost: localhost:42069\r\nUser-Agent: curl/7.81.0\r\nAccept: */*\r\n\r\n",
            3
        );
        
        Request r = Request.requestFromReader(reader);
        
        assertNotNull(r);
        assertEquals(State.DONE, r.state);
        assertEquals("GET", r.requestLine.method);
        assertEquals("/", r.requestLine.requestTarget);
        assertEquals("1.1", r.requestLine.httpVersion);
    }

    @Test
    void testGoodGetRequestLineWithPathSmallChunks() throws Exception {
        ChunkInputStream reader = new ChunkInputStream(
            "GET /coffee HTTP/1.1\r\nHost: localhost:42069\r\nUser-Agent: curl/7.81.0\r\nAccept: */*\r\n\r\n",
            1
        );
        
        Request r = Request.requestFromReader(reader);
        
        assertNotNull(r);
        assertEquals(State.DONE, r.state);
        assertEquals("GET", r.requestLine.method);
        assertEquals("/coffee", r.requestLine.requestTarget);
        assertEquals("1.1", r.requestLine.httpVersion);
    }
}