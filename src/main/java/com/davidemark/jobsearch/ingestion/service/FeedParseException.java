package com.davidemark.jobsearch.ingestion.service;

/** The feed could not be read as XML, or it is not allowed (for example it declares a DOCTYPE). */
public class FeedParseException extends RuntimeException {

    public FeedParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
