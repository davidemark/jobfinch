package com.davidemark.jobsearch.ingestion.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A job posting read from a public source. */
@Entity
@Table(name = "postings")
public class Posting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String source;

    @Column(name = "external_id", nullable = false)
    private String externalId;

    @Column(nullable = false)
    private String title;

    // The description as the feed sent it, HTML. Kept so the cleaning can be redone (docs/adr/0016).
    private String description;

    // The description as plain text: scoring and events use this one (docs/adr/0016).
    @Column(name = "description_text")
    private String descriptionText;

    @Column(nullable = false)
    private String url;

    @Column(name = "published_at")
    private Instant publishedAt;

    // Countries of the locations as the feed wrote them; empty if the feed gave none (docs/adr/0025).
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false, columnDefinition = "text[]")
    private List<String> countries = List.of();

    // True if the feed says the job is fully remote.
    @Column(nullable = false)
    private boolean remote;

    // The company that publishes the feed, or null (docs/adr/0027).
    private String company;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt = Instant.now();

    protected Posting() {
        // required by JPA
    }

    public Posting(String source, String externalId, String title, String url) {
        this.source = source;
        this.externalId = externalId;
        this.title = title;
        this.url = url;
    }

    public Long getId() { return id; }
    public String getSource() { return source; }
    public String getExternalId() { return externalId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getDescriptionText() { return descriptionText; }
    public String getUrl() { return url; }
    public Instant getPublishedAt() { return publishedAt; }
    public Instant getFetchedAt() { return fetchedAt; }
    public List<String> getCountries() { return countries; }
    public boolean isRemote() { return remote; }

    public void setDescription(String description) { this.description = description; }
    public void setDescriptionText(String descriptionText) { this.descriptionText = descriptionText; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
    public void setCountries(List<String> countries) { this.countries = countries == null ? List.of() : List.copyOf(countries); }
    public void setRemote(boolean remote) { this.remote = remote; }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }
}
