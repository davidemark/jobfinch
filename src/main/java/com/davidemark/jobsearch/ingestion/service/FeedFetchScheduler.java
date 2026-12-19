package com.davidemark.jobsearch.ingestion.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Starts the download at the configured times (docs/adr/0017). It assumes one running instance of
 * the application: with two, each would download the feeds.
 */
@Component
public class FeedFetchScheduler {

    private final FeedFetchService fetchService;

    public FeedFetchScheduler(FeedFetchService fetchService) {
        this.fetchService = fetchService;
    }

    @Scheduled(cron = "${jobsearch.fetch.cron}", zone = "${jobsearch.fetch.zone}")
    void run() {
        fetchService.fetchAll();
    }
}
