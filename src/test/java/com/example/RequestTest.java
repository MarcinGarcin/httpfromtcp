package internal.request;

import org.junit.jupiter.api.Test;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;
import com.example.request.Request;
import com.example.request.RequestLine;

public class RequestTest {

    @Test
    public void testGoodGetRequestLine() throws Exception {
        String input = "GET / HTTP/1.1\r\nHost: localhost:42069\r\nUser-Agent: curl/7.81.0\r\nAccept: */*\r\n\r\n";
        ByteArrayInputStream in = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        
        Request r = Request.requestFromReader(in);
        
        assertNotNull(r);
        assertEquals("GET", r.requestLine.method);
        assertEquals("/", r.requestLine.requestTarget);
        assertEquals("1.1", r.requestLine.httpVersion);
    }

    @Test
    public void testGoodGetRequestLineWithPath() throws Exception {
        String input = "GET /coffee HTTP/1.1\r\nHost: localhost:42069\r\nUser-Agent: curl/7.81.0\r\nAccept: */*\r\n\r\n";
        ByteArrayInputStream in = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        
        Request r = Request.requestFromReader(in);
        
        assertNotNull(r);
        assertEquals("GET", r.requestLine.method);
        assertEquals("/coffee", r.requestLine.requestTarget);
        assertEquals("1.1", r.requestLine.httpVersion);
    }

    @Test
    public void testInvalidNumberOfParts() {
        String input = "/coffee HTTP/1.1\r\nHost: localhost:42069\r\nUser-Agent: curl/7.81.0\r\nAccept: */*\r\n\r\n";
        ByteArrayInputStream in = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        
        assertThrows(Exception.class, () -> {
            Request.requestFromReader(in);
        });
    }
}
