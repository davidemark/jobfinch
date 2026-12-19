package com.davidemark.jobsearch.ingestion.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The download of one feed (docs/adr/0017), against a small web server on this computer: real
 * HTTP, no mocks, no real internet. The cases are the ways a site of someone else can disappoint us.
 */
class FeedDownloaderTests {

    private TestFeedServer server;
    private final FeedDownloader downloader = new FeedDownloader(5, 1000);

    @BeforeEach
    void startServer() {
        server = new TestFeedServer();
    }

    @AfterEach
    void stopServer() {
        server.close();
    }

    private byte[] download(String path) {
        return downloader.download(URI.create(server.url(path)));
    }

    @Test
    void returnsTheBodyOfTheFeed() {
        server.respond("/jobs.rss", "<rss/>");

        assertThat(new String(download("/jobs.rss"), StandardCharsets.UTF_8)).isEqualTo("<rss/>");
    }

    @Test
    void introducesItselfWithAPlainNameAndNoPersonalData() {
        // WHY: the owner of a site can see who is reading it, and our name must say what we are
        // without carrying the name or the address of a person.
        server.respond("/jobs.rss", "<rss/>");

        download("/jobs.rss");

        assertThat(server.userAgents).singleElement().asString().startsWith("project-jobsearch/").doesNotContain("@");
    }

    @Test
    void followsARedirect() {
        server.redirect("/old.rss", "/jobs.rss");
        server.respond("/jobs.rss", "<rss/>");

        assertThat(download("/old.rss")).hasSize("<rss/>".length());
    }

    @Test
    void refusesAnAnswerThatIsNotOk() {
        // Nothing is registered for this path, so the server answers 404.
        assertThatThrownBy(() -> download("/missing.rss"))
                .isInstanceOf(FeedDownloadException.class)
                .hasMessageContaining("404");
    }

    @Test
    void refusesAnAnswerThatIsTooLarge() {
        // WHAT IT PROVES: a huge answer cannot fill the memory of the application. The limit is
        // 1000 bytes here; exactly 1000 is accepted and 1001 is not.
        server.respond("/exact.rss", "x".repeat(1000));
        server.respond("/large.rss", "x".repeat(1001));

        assertThat(download("/exact.rss")).hasSize(1000);
        assertThatThrownBy(() -> download("/large.rss"))
                .isInstanceOf(FeedDownloadException.class)
                .hasMessageContaining("larger than 1000 bytes");
    }

    @Test
    void givesUpWhenTheSiteIsTooSlow() {
        // WHAT IT PROVES: a site that does not answer cannot block the download for ever.
        server.respondAfter("/slow.rss", 4000, "<rss/>");

        assertThatThrownBy(() -> new FeedDownloader(1, 1000).download(URI.create(server.url("/slow.rss"))))
                .isInstanceOf(FeedDownloadException.class)
                .hasMessageContaining("timed out");
    }

    @Test
    void failsClearlyWhenNobodyIsListening() {
        String address = server.url("/jobs.rss");
        server.close();

        assertThatThrownBy(() -> downloader.download(URI.create(address)))
                .isInstanceOf(FeedDownloadException.class);
    }
}
