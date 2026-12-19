package com.davidemark.jobsearch.ingestion.dto;

/** One company to read: a name, kept in each of its postings, and the address of its feed. */
public record FeedSource(String name, String feedUrl) {
}
