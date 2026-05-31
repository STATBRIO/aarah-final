package com.aarah.backend.upload.model;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;

/**
 * Streaming handle to a stored object; must be closed after use.
 */
public class StorageObjectStream implements Closeable {

    private final InputStream inputStream;
    private final StorageObjectMetadata metadata;
    private final Closeable closeable;

    public StorageObjectStream(InputStream inputStream, StorageObjectMetadata metadata, Closeable closeable) {
        this.inputStream = inputStream;
        this.metadata = metadata;
        this.closeable = closeable;
    }

    public InputStream inputStream() {
        return inputStream;
    }

    public StorageObjectMetadata metadata() {
        return metadata;
    }

    @Override
    public void close() throws IOException {
        if (closeable != null) {
            closeable.close();
        }
    }
}
