package com.aarah.backend.media.service;

import com.aarah.backend.upload.model.StorageObjectStream;
import org.springframework.core.io.InputStreamResource;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Streams storage-backed media and closes the underlying handle when the stream is consumed.
 */
final class ManagedStorageResource extends InputStreamResource {

    private final StorageObjectStream handle;
    private final long contentLength;

    ManagedStorageResource(StorageObjectStream handle, long contentLength) {
        super(handle.inputStream());
        this.handle = handle;
        this.contentLength = contentLength;
    }

    @Override
    public long contentLength() {
        return contentLength >= 0 ? contentLength : -1;
    }

    @Override
    public InputStream getInputStream() throws IOException {
        return new FilterInputStream(super.getInputStream()) {
            @Override
            public void close() throws IOException {
                try {
                    super.close();
                } finally {
                    handle.close();
                }
            }
        };
    }
}
