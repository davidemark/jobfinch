package com.davidemark.jobsearch.ingestion.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.davidemark.jobsearch.TestcontainersConfiguration;
import com.davidemark.jobsearch.ingestion.model.Posting;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Tests the repository against a real PostgreSQL with the real Flyway migrations.
 *
 * WHY NO MOCK: what is being tested is the schema, the mapping and the database
 * constraints, and a mock would hide exactly those (see docs/adr/0007).
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class PostingRepositoryTests {

    @Autowired
    PostingRepository repository;

    @Test
    void savesAndFindsAPostingBySourceAndExternalId() {
        // WHAT IT PROVES: the entity matches the table created by V1, so Hibernate's
        // validation passes and a posting can be stored and read back.
        repository.saveAndFlush(new Posting("example", "abc-1", "Java Developer", "https://example.com/jobs/1"));

        assertThat(repository.findBySourceAndExternalId("example", "abc-1"))
                .hasValueSatisfying(p -> assertThat(p.getTitle()).isEqualTo("Java Developer"));
    }

    @Test
    void rejectsTheSamePostingTwice() {
        // WHAT IT PROVES: the unique constraint on (source, external_id) stops duplicates.
        // WHY: until a faster check is added, this is what keeps a posting from being stored
        // (and notified) twice.
        repository.saveAndFlush(new Posting("example", "abc-2", "Java Developer", "https://example.com/jobs/2"));

        assertThatThrownBy(() -> repository.saveAndFlush(
                new Posting("example", "abc-2", "Same posting again", "https://example.com/jobs/2")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void allowsTheSameExternalIdFromAnotherSource() {
        // WHAT IT PROVES: the key is the pair, not the external id alone, because two
        // sources can use the same id for different postings.
        repository.saveAndFlush(new Posting("source-a", "1", "A", "https://a.example/1"));
        repository.saveAndFlush(new Posting("source-b", "1", "B", "https://b.example/1"));

        assertThat(repository.count()).isEqualTo(2);
    }
}
