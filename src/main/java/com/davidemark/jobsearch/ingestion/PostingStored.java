package com.davidemark.jobsearch.ingestion;

/**
 * Published when a new posting has been stored. It is part of the public API of the
 * ingestion module (docs/adr/0012): other modules react to it without reading
 * ingestion's data, so it carries what they need. Its fields are a contract.
 */
public record PostingStored(Long postingId, String title, String description, String url) {
}
