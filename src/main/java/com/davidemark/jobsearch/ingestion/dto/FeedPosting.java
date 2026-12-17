package com.davidemark.jobsearch.ingestion.dto;

import java.time.Instant;

/** One posting as read from a feed, before it is stored. */
public record FeedPosting(
        String externalId,
        String title,
        String description,
        String url,
        Instant publishedAt) {
}
