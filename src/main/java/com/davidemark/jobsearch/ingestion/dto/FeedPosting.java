package com.davidemark.jobsearch.ingestion.dto;

import java.time.Instant;
import java.util.List;

/**
 * One posting as read from a feed, before it is stored.
 *
 * @param countries names of the countries of its locations, as the feed writes them (may be empty)
 * @param remote    true if the feed says the job is fully remote
 * @param company   the company that publishes the feed (the title of the feed), or null if it has none
 */
public record FeedPosting(
        String externalId,
        String title,
        String description,
        String url,
        Instant publishedAt,
        List<String> countries,
        boolean remote,
        String company) {

    public FeedPosting {
        countries = countries == null ? List.of() : List.copyOf(countries);
    }
}
