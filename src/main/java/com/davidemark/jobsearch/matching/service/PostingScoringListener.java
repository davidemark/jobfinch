package com.davidemark.jobsearch.matching.service;

import com.davidemark.jobsearch.ingestion.PostingStored;
import com.davidemark.jobsearch.matching.PostingScored;
import com.davidemark.jobsearch.matching.dto.ScoreResult;
import com.davidemark.jobsearch.matching.model.SkillProfile;
import com.davidemark.jobsearch.matching.repository.ScoreRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Scores every new posting for every user. It reads the "posting stored" event from Kafka
 * (docs/adr/0020).
 *
 * Kafka delivers a message at least once, so the same posting can arrive twice. The work is
 * idempotent: a posting already scored for a user is skipped, and a score is stored only once.
 * Each message is handled in its own transaction. If it fails, the transaction is rolled back and
 * the message is tried again a few times; after that it goes to the dead-letter topic
 * (see {@link KafkaErrorHandling}). A message that cannot be read as a posting event goes there at
 * once, because trying again cannot help.
 */
@Component
public class PostingScoringListener {

    private static final Logger log = LoggerFactory.getLogger(PostingScoringListener.class);

    private final SkillProfileSource profiles;
    private final PostingScorer scorer;
    private final ScoreRepository scores;
    private final ApplicationEventPublisher events;

    public PostingScoringListener(SkillProfileSource profiles, PostingScorer scorer, ScoreRepository scores,
            ApplicationEventPublisher events) {
        this.profiles = profiles;
        this.scorer = scorer;
        this.scores = scores;
        this.events = events;
    }

    @KafkaListener(topics = "postings.stored", groupId = "matching")
    @Transactional
    public void on(PostingStored event) {
        for (String userId : profiles.userIds()) {
            if (scores.existsByPostingIdAndUserId(event.postingId(), userId)) {
                continue;
            }
            SkillProfile profile;
            try {
                profile = profiles.profileFor(userId);
            } catch (InvalidProfileException | ProfileNotFoundException e) {
                // One broken profile must not stop the others, nor make the event retry forever.
                log.warn("Skipping user '{}': {}", userId, e.getMessage());
                continue;
            }
            ScoreResult result = scorer.score(profile, event.title(), event.description());
            // The check above only saves work; this is what makes it safe when two handlers
            // run at the same time.
            int stored = scores.insertIfAbsent(event.postingId(), userId, result.score(),
                    result.meetsThreshold(), result.explanation());
            // Announced only when this run stored the score, and in the same transaction, so a
            // redelivered event cannot announce the same posting twice (docs/adr/0014).
            if (stored == 1 && result.meetsThreshold()) {
                events.publishEvent(new PostingScored(userId, event.postingId(), event.title(), event.url(),
                        result.score(), result.explanation()));
            }
        }
    }
}
