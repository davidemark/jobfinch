package com.davidemark.jobsearch.notification.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** A posting that reached a user's threshold and is waiting for the next digest. */
@Entity
@Table(name = "pending_notifications")
public class PendingNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "posting_id", nullable = false)
    private Long postingId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String url;

    @Column(nullable = false)
    private int score;

    @Column(nullable = false)
    private String explanation;

    // The company that published the posting; null if unknown (docs/adr/0027).
    private String company;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "sent_at")
    private Instant sentAt;

    protected PendingNotification() {
        // required by JPA
    }

    /** A new entry, not yet sent. Normally stored by the repository from an event; tests use this to build one. */
    public PendingNotification(String userId, Long postingId, String title, String url, int score,
            String explanation) {
        this.userId = userId;
        this.postingId = postingId;
        this.title = title;
        this.url = url;
        this.score = score;
        this.explanation = explanation;
    }

    /** A new entry with the company that published the posting. */
    public PendingNotification(String userId, Long postingId, String title, String url, int score,
            String explanation, String company) {
        this(userId, postingId, title, url, score, explanation);
        this.company = company;
    }

    public Long getId() { return id; }
    public String getUserId() { return userId; }
    public Long getPostingId() { return postingId; }
    public String getTitle() { return title; }
    public String getUrl() { return url; }
    public int getScore() { return score; }
    public String getExplanation() { return explanation; }
    public String getCompany() { return company; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getSentAt() { return sentAt; }
}
