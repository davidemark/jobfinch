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

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "sent_at")
    private Instant sentAt;

    protected PendingNotification() {
        // required by JPA
    }

    public Long getId() { return id; }
    public String getUserId() { return userId; }
    public Long getPostingId() { return postingId; }
    public String getTitle() { return title; }
    public String getUrl() { return url; }
    public int getScore() { return score; }
    public String getExplanation() { return explanation; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getSentAt() { return sentAt; }
}
