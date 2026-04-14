package com.example;

import java.io.InputStream;
import java.io.IOException;

public class ChunkInputStream extends InputStream {
    private byte[] data;
    private int numBytesPerRead;
    private int pos;

    public ChunkInputStream(String data, int numBytesPerRead) {
        this.data = data.getBytes();
        this.numBytesPerRead = numBytesPerRead;
        this.pos = 0;
    }

    @Override
    public int read(byte[] b, int off, int len) throws IOException {
        if (pos >= data.length) {
            return -1;
        }
        int bytesToRead = Math.min(numBytesPerRead, len);
        int endIndex = Math.min(pos + bytesToRead, data.length);
        int actualRead = endIndex - pos;

        System.arraycopy(data, pos, b, off, actualRead);
        pos += actualRead;

        return actualRead;
    }

    @Override
    public int read() throws IOException {
        if (pos >= data.length) return -1;
        return data[pos++] & 0xFF;
    }
}
