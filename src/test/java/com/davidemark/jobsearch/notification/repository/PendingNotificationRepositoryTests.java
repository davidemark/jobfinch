package com.davidemark.jobsearch.notification.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.davidemark.jobsearch.TestcontainersConfiguration;
import com.davidemark.jobsearch.notification.model.PendingNotification;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

/** Against a real PostgreSQL: what is tested is the table, its key and the conflict handling. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class PendingNotificationRepositoryTests {

    @Autowired
    PendingNotificationRepository repository;

    @Test
    void storesAnEntryOnlyOncePerUserAndPosting() {
        // WHAT IT PROVES: a redelivered event does not create a second entry, and does not fail.
        int first = repository.insertIfAbsent("user-a", 1L, "Java Developer", "https://example.com/1", 13, "Java +10");
        int second = repository.insertIfAbsent("user-a", 1L, "Java Developer", "https://example.com/1", 13, "Java +10");

        assertThat(first).isEqualTo(1);
        assertThat(second).isZero();
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void theSamePostingCanBeQueuedForTwoUsers() {
        repository.insertIfAbsent("user-a", 1L, "Java Developer", "https://example.com/1", 13, "Java +10");
        repository.insertIfAbsent("user-b", 1L, "Java Developer", "https://example.com/1", 9, "Java +5");

        assertThat(repository.count()).isEqualTo(2);
    }

    @Test
    void listsOnlyTheUnsentEntriesOfAUserBestFirst() {
        // WHAT IT PROVES: the digest query is per user and ordered by score, then by arrival.
        repository.insertIfAbsent("user-a", 1L, "Minor", "https://example.com/1", 8, "x");
        repository.insertIfAbsent("user-a", 2L, "Best", "https://example.com/2", 15, "x");
        repository.insertIfAbsent("user-b", 3L, "Someone else", "https://example.com/3", 20, "x");

        assertThat(repository.findByUserIdAndSentAtIsNullOrderByScoreDescIdAsc("user-a"))
                .extracting(PendingNotification::getTitle)
                .containsExactly("Best", "Minor");
    }
}
