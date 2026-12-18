package com.davidemark.jobsearch.matching.service;

import com.davidemark.jobsearch.ingestion.PostingStored;
import com.davidemark.jobsearch.matching.dto.ScoreResult;
import com.davidemark.jobsearch.matching.model.SkillProfile;
import com.davidemark.jobsearch.matching.repository.ScoreRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Scores every new posting for every user (docs/adr/0012).
 *
 * It runs after the posting is committed, in its own transaction. If it fails, the event
 * stays unhandled and is retried, so the work is idempotent: a posting already scored for
 * a user is skipped.
 */
@Component
public class PostingScoringListener {

    private static final Logger log = LoggerFactory.getLogger(PostingScoringListener.class);

    private final SkillProfileSource profiles;
    private final PostingScorer scorer;
    private final ScoreRepository scores;

    public PostingScoringListener(SkillProfileSource profiles, PostingScorer scorer, ScoreRepository scores) {
        this.profiles = profiles;
        this.scorer = scorer;
        this.scores = scores;
    }

    @ApplicationModuleListener
    void on(PostingStored event) {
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
            scores.insertIfAbsent(event.postingId(), userId, result.score(), result.meetsThreshold(),
                    result.explanation());
        }
    }
}
