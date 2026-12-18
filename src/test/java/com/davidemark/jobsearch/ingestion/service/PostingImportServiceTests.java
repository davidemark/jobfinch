package com.davidemark.jobsearch.ingestion.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.davidemark.jobsearch.TestcontainersConfiguration;
import com.davidemark.jobsearch.ingestion.PostingStored;
import com.davidemark.jobsearch.ingestion.dto.ImportResult;
import com.davidemark.jobsearch.ingestion.model.Posting;
import com.davidemark.jobsearch.ingestion.repository.PostingRepository;
import java.io.InputStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

/**
 * Parser, service and repository together, against a real PostgreSQL (see docs/adr/0007).
 * No mocks: what matters here is that the pieces work together and that the database
 * keeps each posting once.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, PostingImportService.class, TeamtailorFeedParser.class,
        DescriptionCleaner.class})
@RecordApplicationEvents
class PostingImportServiceTests {

    @Autowired
    PostingImportService service;

    @Autowired
    PostingRepository repository;

    @Autowired
    ApplicationEvents events;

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

    @Test
    void announcesEachNewPostingToTheOtherModules() {
        // WHAT IT PROVES: one PostingStored event per new posting, carrying what other
        // modules need (docs/adr/0012). Ingestion does not know who listens.
        service.importFeed("example", sample());

        assertThat(events.stream(PostingStored.class))
                .extracting(PostingStored::title)
                .containsExactlyInAnyOrder("Backend Developer (Java)", "Support & Success Specialist",
                        "Frontend Developer (React)");
        assertThat(events.stream(PostingStored.class)).allSatisfy(e -> assertThat(e.postingId()).isNotNull());
    }

    @Test
    void doesNotAnnounceAPostingItAlreadyKnows() {
        // WHY: an event per duplicate would score and notify the same posting again.
        service.importFeed("example", sample());
        events.clear();

        service.importFeed("example", sample());

        assertThat(events.stream(PostingStored.class)).isEmpty();
    }

    @Test
    void storesTheOriginalHtmlAndTheCleanText() {
        // WHAT IT PROVES: both versions are kept (docs/adr/0016): the original, so the cleaning can
        // be redone, and the text. A posting with no description has neither.
        service.importFeed("example", sample());

        Posting backend = repository.findAll().stream()
                .filter(p -> p.getTitle().equals("Backend Developer (Java)")).findFirst().orElseThrow();
        Posting support = repository.findAll().stream()
                .filter(p -> p.getTitle().startsWith("Support")).findFirst().orElseThrow();
        assertThat(backend.getDescription()).startsWith("<p>We build a payments platform.</p>");
        assertThat(backend.getDescriptionText()).isEqualTo("We build a payments platform.\n\n- Java\n- Kafka");
        assertThat(support.getDescription()).isNull();
        assertThat(support.getDescriptionText()).isNull();
    }

    @Test
    void theEventCarriesTheTextAndNotTheHtml() {
        // WHY: other modules must score the text (docs/adr/0016), never the markup.
        service.importFeed("example", sample());

        assertThat(events.stream(PostingStored.class).filter(e -> e.title().startsWith("Backend")))
                .singleElement()
                .satisfies(e -> assertThat(e.description()).isEqualTo("We build a payments platform.\n\n- Java\n- Kafka"));
    }
}
