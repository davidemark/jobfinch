package com.davidemark.jobsearch.ingestion.dto;

/** The outcome of one download run: how many sources were read and how many failed. */
public record FetchResult(int succeeded, int failed) {
}
