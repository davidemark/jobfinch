package com.davidemark.jobsearch.matching.service;

import com.davidemark.jobsearch.ingestion.PostingStored;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Receives the "posting stored" event from Kafka (docs/adr/0020). This is the normal way. It is
 * not used with the profile {@code no-kafka}, where {@link LocalPostingScoringListener} takes
 * its place (docs/adr/0023).
 *
 * Kafka delivers a message at least once, so the same posting can arrive twice; the scoring is
 * idempotent (see {@link PostingScoringService}). If scoring fails, the message is tried again a
 * few times; after that it goes to the dead-letter topic (see {@link KafkaErrorHandling}). A
 * message that cannot be read as a posting event goes there at once, because trying again
 * cannot help.
 */
@Component
@Profile("!no-kafka")
class PostingScoringListener {

    private final PostingScoringService scoring;

    PostingScoringListener(PostingScoringService scoring) {
        this.scoring = scoring;
    }

    @KafkaListener(topics = "postings.stored", groupId = "matching")
    public void on(PostingStored event) {
        scoring.score(event);
    }
}
