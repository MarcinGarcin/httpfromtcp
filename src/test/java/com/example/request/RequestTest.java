package com.example.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.io.EOFException;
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

    @Test
    void testQueryParamsAndPath() throws Exception {
        ChunkInputStream reader = new ChunkInputStream(
            "GET /search?q=hello%20world&page=2 HTTP/1.1\r\nHost: localhost\r\n\r\n",
            5
        );

        Request r = Request.requestFromReader(reader);

        assertEquals("/search", r.path());
        assertEquals("q=hello%20world&page=2", r.query());
        assertEquals("hello world", r.queryParam("q"));
        assertEquals("2", r.queryParam("page"));
    }

    @Test
    void testPostRequestWithBody() throws Exception {
        ChunkInputStream reader = new ChunkInputStream(
            "POST /items HTTP/1.1\r\nHost: localhost\r\nContent-Length: 11\r\n\r\nhello world",
            4
        );

        Request r = Request.requestFromReader(reader);

        assertEquals("POST", r.method());
        assertEquals("/items", r.path());
        assertEquals("hello world", r.bodyAsString());
    }

    @Test
    void testIncompleteRequestThrowsEof() {
        ChunkInputStream reader = new ChunkInputStream("GET / HTTP/1.1\r\nHost: localhost\r\n", 4);

        assertThrows(EOFException.class, () -> Request.requestFromReader(reader));
    }
}
