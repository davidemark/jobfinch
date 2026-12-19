package com.davidemark.jobsearch.ingestion.service;

/** The list of sources exists but cannot be used. */
public class InvalidSourcesException extends RuntimeException {

    public InvalidSourcesException(String message) {
        super(message);
    }

    public InvalidSourcesException(String message, Throwable cause) {
        super(message, cause);
    }
}
