package com.davidemark.jobsearch.matching.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** The score of one posting for one user, with the reasons. */
@Entity
@Table(name = "scores")
public class Score {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "posting_id", nullable = false)
    private Long postingId;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(nullable = false)
    private int score;

    @Column(name = "meets_threshold", nullable = false)
    private boolean meetsThreshold;

    @Column(nullable = false)
    private String explanation;

    @Column(name = "scored_at", nullable = false)
    private Instant scoredAt = Instant.now();

    protected Score() {
        // required by JPA
    }

    public Score(Long postingId, String userId, int score, boolean meetsThreshold, String explanation) {
        this.postingId = postingId;
        this.userId = userId;
        this.score = score;
        this.meetsThreshold = meetsThreshold;
        this.explanation = explanation;
    }

    public Long getId() { return id; }
    public Long getPostingId() { return postingId; }
    public String getUserId() { return userId; }
    public int getScore() { return score; }
    public boolean isMeetsThreshold() { return meetsThreshold; }
    public String getExplanation() { return explanation; }
    public Instant getScoredAt() { return scoredAt; }
}
