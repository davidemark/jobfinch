package com.davidemark.jobsearch.ingestion.dto;

/** What an import did: new postings stored, ones already known, items skipped. */
public record ImportResult(int imported, int duplicates, int skipped) {
}
