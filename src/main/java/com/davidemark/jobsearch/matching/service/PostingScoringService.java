package com.davidemark.jobsearch.matching.service;

import com.davidemark.jobsearch.ingestion.PostingStored;
import com.davidemark.jobsearch.matching.PostingScored;
import com.davidemark.jobsearch.matching.dto.ScoreResult;
import com.davidemark.jobsearch.matching.model.SkillProfile;
import com.davidemark.jobsearch.matching.repository.ScoreRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Scores one new posting for every user. The two ways to receive the "posting stored" event
 * ({@link PostingScoringListener} for Kafka, {@link LocalPostingScoringListener} without it,
 * docs/adr/0023) both call this class, so the work is the same in both.
 *
 * The event can arrive twice (Kafka delivers at least once, and a restart can repeat one). The
 * work is idempotent: a posting already scored for a user is skipped, and a score is stored only
 * once. Each call is one transaction. If it fails, it is rolled back and the caller tries again.
 */
@Component
class PostingScoringService {

    private static final Logger log = LoggerFactory.getLogger(PostingScoringService.class);

    private final SkillProfileSource profiles;
    private final PostingScorer scorer;
    private final ScoreRepository scores;
    private final ApplicationEventPublisher events;

    PostingScoringService(SkillProfileSource profiles, PostingScorer scorer, ScoreRepository scores,
            ApplicationEventPublisher events) {
        this.profiles = profiles;
        this.scorer = scorer;
        this.scores = scores;
        this.events = events;
    }

    @Transactional
    void score(PostingStored event) {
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
            if (!profile.acceptsPlace(event.countries(), event.remote())) {
                // Not in this user's countries: no score is stored (docs/adr/0025).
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
                        result.score(), result.explanation(), event.company()));
            }
        }
    }
}
