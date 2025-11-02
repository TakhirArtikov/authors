package com.ts.authors.exception;

public class OpenLibraryClientException extends RuntimeException {

    public OpenLibraryClientException(String message, Throwable cause) {
        super(message, cause);
    }

    public OpenLibraryClientException(String message) {
        super(message);
    }
}
