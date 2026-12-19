package com.davidemark.jobsearch.ingestion.service;

/** A feed could not be downloaded: the site did not answer, answered with an error, or sent too much. */
public class FeedDownloadException extends RuntimeException {

    public FeedDownloadException(String message) {
        super(message);
    }

    public FeedDownloadException(String message, Throwable cause) {
        super(message, cause);
    }
}
