package com.davidemark.jobsearch.ingestion.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.davidemark.jobsearch.ingestion.dto.FeedSource;
import com.davidemark.jobsearch.ingestion.service.InvalidSourcesException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The list of companies to read (docs/adr/0017). Real files in a temporary folder, nothing mocked.
 * The list comes from a person, so every way to write it wrongly gets a clear error.
 */
class FileFeedSourcesTests {

    @TempDir
    Path dir;

    private FileFeedSources sourcesFrom(String yaml) throws IOException {
        Path file = dir.resolve("sources.yml");
        Files.writeString(file, yaml);
        return new FileFeedSources(file);
    }

    @Test
    void readsTheSourcesInTheFile() throws IOException {
        var sources = sourcesFrom("""
                sources:
                  - name: company-a
                    feed-url: https://careers.example.com/jobs.rss
                  - name: company_b.2
                    feed-url: https://other.example.org/jobs.rss
                """);

        assertThat(sources.all()).containsExactly(
                new FeedSource("company-a", "https://careers.example.com/jobs.rss"),
                new FeedSource("company_b.2", "https://other.example.org/jobs.rss"));
    }

    @Test
    void aMissingFileMeansNoSources() {
        // WHY: on a new computer the file does not exist yet, and that is not an error.
        assertThat(new FileFeedSources(dir.resolve("nothing.yml")).all()).isEmpty();
    }

    @Test
    void anEmptyListMeansNoSources() throws IOException {
        assertThat(sourcesFrom("sources: []\n").all()).isEmpty();
    }

    @Test
    void refusesAddressesThatAreNotHttps() throws IOException {
        // WHY: a feed read over plain http can be changed on the way.
        assertThatThrownBy(() -> sourcesFrom("sources:\n  - name: a\n    feed-url: http://careers.example.com/jobs.rss\n").all())
                .isInstanceOf(InvalidSourcesException.class)
                .hasMessageContaining("https");
    }

    @Test
    void refusesAddressesWithAPassword() throws IOException {
        // WHY: a secret in the address would end in logs and in the list that is easy to share.
        assertThatThrownBy(() -> sourcesFrom("sources:\n  - name: a\n    feed-url: https://user:pw@careers.example.com/jobs.rss\n").all())
                .isInstanceOf(InvalidSourcesException.class);
    }

    @Test
    void refusesNamesWithOddCharacters() throws IOException {
        // WHY: the name is stored with every posting and written in the logs.
        assertThatThrownBy(() -> sourcesFrom("sources:\n  - name: 'a b/../c'\n    feed-url: https://x.example.com/jobs.rss\n").all())
                .isInstanceOf(InvalidSourcesException.class)
                .hasMessageContaining("not valid");
    }

    @Test
    void refusesTheSameNameTwice() throws IOException {
        // WHY: the name is part of the identity of a posting, so two sources must not share it.
        assertThatThrownBy(() -> sourcesFrom("""
                sources:
                  - name: a
                    feed-url: https://one.example.com/jobs.rss
                  - name: a
                    feed-url: https://two.example.com/jobs.rss
                """).all())
                .isInstanceOf(InvalidSourcesException.class)
                .hasMessageContaining("twice");
    }

    @Test
    void refusesEntriesWithMissingFields() throws IOException {
        assertThatThrownBy(() -> sourcesFrom("sources:\n  - name: a\n").all())
                .isInstanceOf(InvalidSourcesException.class);
    }

    @Test
    void refusesAFileThatIsNotAListOfSources() throws IOException {
        assertThatThrownBy(() -> sourcesFrom("- just\n- a list\n").all()).isInstanceOf(InvalidSourcesException.class);
        assertThatThrownBy(() -> sourcesFrom("sources: [unclosed\n").all()).isInstanceOf(InvalidSourcesException.class);
    }
}
