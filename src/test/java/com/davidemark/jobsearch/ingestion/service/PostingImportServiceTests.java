package com.davidemark.jobsearch.ingestion.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.davidemark.jobsearch.TestcontainersConfiguration;
import com.davidemark.jobsearch.ingestion.dto.ImportResult;
import com.davidemark.jobsearch.ingestion.repository.PostingRepository;
import java.io.InputStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

/**
 * Parser, service and repository together, against a real PostgreSQL (see docs/adr/0007).
 * No mocks: what matters here is that the pieces work together and that the database
 * keeps each posting once.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, PostingImportService.class, TeamtailorFeedParser.class})
class PostingImportServiceTests {

    @Autowired
    PostingImportService service;

    @Autowired
    PostingRepository repository;

    private InputStream sample() {
        return getClass().getResourceAsStream("/feeds/teamtailor-sample.rss");
    }

    @Test
    void storesTheValidPostingsOfAFeed() {
        ImportResult result = service.importFeed("example", sample());

        assertThat(result).isEqualTo(new ImportResult(3, 0, 1));
        assertThat(repository.count()).isEqualTo(3);
    }

    @Test
    void importingTheSameFeedTwiceStoresEachPostingOnce() {
        // WHAT IT PROVES: the second run finds everything already known. This is what
        // lets the feed be read again and again without duplicates or repeated notifications.
        service.importFeed("example", sample());

        ImportResult second = service.importFeed("example", sample());

        assertThat(second).isEqualTo(new ImportResult(0, 3, 1));
        assertThat(repository.count()).isEqualTo(3);
    }

    @Test
    void sameFeedFromAnotherSourceIsStoredAgain() {
        // WHAT IT PROVES: the source is part of the identity of a posting.
        service.importFeed("company-a", sample());

        ImportResult other = service.importFeed("company-b", sample());

        assertThat(other.imported()).isEqualTo(3);
        assertThat(repository.count()).isEqualTo(6);
    }
}
