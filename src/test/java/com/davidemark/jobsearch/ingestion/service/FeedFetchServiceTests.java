package com.davidemark.jobsearch.ingestion.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.davidemark.jobsearch.TestcontainersConfiguration;
import com.davidemark.jobsearch.ingestion.dto.FeedSource;
import com.davidemark.jobsearch.ingestion.dto.FetchResult;
import com.davidemark.jobsearch.ingestion.repository.PostingRepository;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;

/**
 * The download run (docs/adr/0017): a real web server on this computer, the real importer and a
 * real PostgreSQL. The list of sources is a plain lambda, not a mock: it is a one-method interface.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, PostingImportService.class, TeamtailorFeedParser.class,
        DescriptionCleaner.class, FeedDownloader.class})
@ExtendWith(OutputCaptureExtension.class)
class FeedFetchServiceTests {

    @Autowired
    PostingImportService importer;

    @Autowired
    FeedDownloader downloader;

    @Autowired
    PostingRepository repository;

    private TestFeedServer server;

    @BeforeEach
    void startServer() {
        server = new TestFeedServer();
    }

    @AfterEach
    void stopServer() {
        server.close();
    }

    private FeedFetchService service(FeedSource... sources) {
        return new FeedFetchService(() -> List.of(sources), downloader, importer);
    }

    private FeedSource source(String name, String path) {
        return new FeedSource(name, server.url(path));
    }

    private String sample() throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/feeds/teamtailor-sample.rss")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void downloadsAndStoresTheFeedOfEachSource() throws IOException {
        server.respond("/a.rss", sample());
        server.respond("/b.rss", sample());

        FetchResult result = service(source("company-a", "/a.rss"), source("company-b", "/b.rss")).fetchAll();

        assertThat(result).isEqualTo(new FetchResult(2, 0));
        // 3 valid postings in the sample, stored once for each source.
        assertThat(repository.count()).isEqualTo(6);
    }

    @Test
    void aBrokenSourceDoesNotStopTheOthers(CapturedOutput output) throws IOException {
        // WHAT IT PROVES: one site that is down must not stop the postings of the others, and the log
        // says which source failed and why (docs/adr/0017, point 4).
        server.respond("/good.rss", sample());

        FetchResult result = service(source("broken", "/missing.rss"), source("good", "/good.rss")).fetchAll();

        assertThat(result).isEqualTo(new FetchResult(1, 1));
        assertThat(repository.count()).isEqualTo(3);
        assertThat(output).contains("Source broken not downloaded").contains("404");
    }

    @Test
    void aSourceThatSendsSomethingElseThanAFeedIsSkipped(CapturedOutput output) {
        server.respond("/page.rss", "this is not a feed");

        FetchResult result = service(source("page", "/page.rss")).fetchAll();

        assertThat(result).isEqualTo(new FetchResult(0, 1));
        assertThat(repository.count()).isZero();
        assertThat(output).contains("Source page not downloaded");
    }

    @Test
    void downloadingAgainStoresNothingTwice() throws IOException {
        // WHY: the feeds are read four times a day, so most postings are already known each time.
        server.respond("/a.rss", sample());
        FeedFetchService service = service(source("company-a", "/a.rss"));

        service.fetchAll();
        FetchResult second = service.fetchAll();

        assertThat(second).isEqualTo(new FetchResult(1, 0));
        assertThat(repository.count()).isEqualTo(3);
    }

    @Test
    void warnsWhenAFeedHasNoPostings(CapturedOutput output) {
        // WHY: a feed that is empty or no longer used is easy to miss (docs/adr/0017, point 5).
        server.respond("/empty.rss", """
                <?xml version="1.0" encoding="UTF-8"?>
                <rss version="2.0"><channel><title>Empty</title></channel></rss>
                """);

        FetchResult result = service(source("empty", "/empty.rss")).fetchAll();

        assertThat(result).isEqualTo(new FetchResult(1, 0));
        assertThat(output).contains("Source empty has no postings");
    }

    @Test
    void warnsWhenAFeedHasExactlyTheMaximumNumberOfPostings(CapturedOutput output) {
        // WHY: Teamtailor feeds stop at 100 postings, so a feed of exactly 100 may be cut.
        StringBuilder feed = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?><rss version=\"2.0\"><channel><title>Big</title>");
        for (int i = 1; i <= 100; i++) {
            feed.append("<item><title>Job ").append(i).append("</title><link>https://careers.example.com/jobs/")
                    .append(i).append("</link><guid>guid-").append(i).append("</guid></item>");
        }
        feed.append("</channel></rss>");
        server.respond("/big.rss", feed.toString());

        service(source("big", "/big.rss")).fetchAll();

        assertThat(repository.count()).isEqualTo(100);
        assertThat(output).contains("Source big has exactly 100 postings");
    }

    @Test
    void aListThatCannotBeUsedStopsTheRunWithoutAnError(CapturedOutput output) {
        FeedFetchService service = new FeedFetchService(() -> {
            throw new InvalidSourcesException("The sources file must have a list called 'sources'");
        }, downloader, importer);

        assertThat(service.fetchAll()).isEqualTo(new FetchResult(0, 0));
        assertThat(output).contains("cannot be used");
    }

    @Test
    void noSourcesMeansNothingToDo(CapturedOutput output) {
        assertThat(service().fetchAll()).isEqualTo(new FetchResult(0, 0));
        assertThat(output).contains("No sources are configured");
    }
}
