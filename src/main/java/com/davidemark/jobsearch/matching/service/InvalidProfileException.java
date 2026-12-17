package com.davidemark.jobsearch.matching.service;

/** A profile file exists but cannot be used, or the user id is not allowed. */
public class InvalidProfileException extends RuntimeException {

    public InvalidProfileException(String message) {
        super(message);
    }

    public InvalidProfileException(String message, Throwable cause) {
        super(message, cause);
    }
}
