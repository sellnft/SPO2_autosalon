package org.example.backend.exception;

public class VinAlreadyExistsException extends RuntimeException {
    public VinAlreadyExistsException(String message) {
        super(message);
    }
}
