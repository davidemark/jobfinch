package com.davidemark.jobsearch.notification.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Starts the digest at the configured time (docs/adr/0013). It assumes one running instance of
 * the application: with two, each would send the digest.
 */
@Component
public class DigestScheduler {

    private final DigestService digests;

    public DigestScheduler(DigestService digests) {
        this.digests = digests;
    }

    @Scheduled(cron = "${jobsearch.notification.digest-cron}", zone = "${jobsearch.notification.zone}")
    void run() {
        digests.sendDigests();
    }
}
