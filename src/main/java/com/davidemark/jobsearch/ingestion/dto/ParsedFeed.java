package com.davidemark.jobsearch.ingestion.dto;

import java.util.List;

/** The result of reading a feed: the valid postings and how many items were skipped. */
public record ParsedFeed(List<FeedPosting> postings, int skipped) {
}
