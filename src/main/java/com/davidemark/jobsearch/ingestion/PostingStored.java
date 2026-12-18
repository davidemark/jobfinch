package com.davidemark.jobsearch.ingestion;

/**
 * Published when a new posting has been stored. It is part of the public API of the
 * ingestion module (docs/adr/0012): other modules react to it without reading
 * ingestion's data, so it carries what they need. Its fields are a contract.
 *
 * <p>The description is plain text, not the HTML of the feed (docs/adr/0016).
 */
public record PostingStored(Long postingId, String title, String description, String url) {
}
