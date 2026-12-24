package com.davidemark.jobsearch.notification.service;

import com.davidemark.jobsearch.matching.PostingScored;
import com.davidemark.jobsearch.notification.repository.PendingNotificationRepository;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Keeps the postings that reached a user's threshold until the next digest (docs/adr/0014).
 * It stores what the digest needs, so building the digest does not depend on other modules.
 */
@Component
public class PostingScoredListener {

    private final PendingNotificationRepository pending;

    public PostingScoredListener(PendingNotificationRepository pending) {
        this.pending = pending;
    }

    @ApplicationModuleListener
    void on(PostingScored event) {
        pending.insertIfAbsent(event.userId(), event.postingId(), event.title(), event.url(),
                event.score(), event.explanation(), event.company());
    }
}
