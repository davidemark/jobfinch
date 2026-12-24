package com.davidemark.jobsearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.davidemark.jobsearch.ingestion.service.PostingImportService;
import com.davidemark.jobsearch.matching.repository.ScoreRepository;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

/**
 * The country rule on the whole path, from a feed to the scores (docs/adr/0025). Real PostgreSQL
 * and real Kafka. The user of this test wants Denmark and Sweden.
 *
 * WHAT IT PROVES: a posting in Denmark, one in Sweden (also listed with Germany, with other
 * letters), a fully remote one in Germany and one with no place are scored; the one in
 * Singapore is not.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "jobsearch.profiles-dir=src/test/resources/profiles-countries")
class CountryFilterPipelineTests {

    @Autowired
    PostingImportService importService;

    @Autowired
    ScoreRepository scores;

    @Autowired
    JdbcTemplate jdbc;

    @AfterEach
    void cleanUp() {
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(jdbc.queryForList(
                        "SELECT listener_id, event_type, serialized_event FROM event_publication "
                                + "WHERE completion_date IS NULL")).isEmpty());
        jdbc.update("DELETE FROM pending_notifications");
        jdbc.update("DELETE FROM scores");
        jdbc.update("DELETE FROM postings");
        jdbc.update("DELETE FROM event_publication");
    }

    @Test
    void onlyThePostingsOfTheWantedCountriesOrRemoteOrWithoutAPlaceAreScored() {
        importService.importFeed("example", getClass().getResourceAsStream("/feeds/teamtailor-locations.rss"));

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(scores.count()).isEqualTo(4));
        List<String> scored = jdbc.queryForList(
                "SELECT p.title FROM scores s JOIN postings p ON p.id = s.posting_id ORDER BY p.title", String.class);
        assertThat(scored).containsExactly("Java Developer in Denmark", "Java Developer in Sweden or Germany",
                "Java Developer without a place", "Remote Java Engineer based in Germany");
    }

    @Test
    void theCompanyIsStoredAndReachesTheWaitingNotifications() {
        // WHAT IT PROVES: the name of the company goes from the feed through the posting, the events
        // and the scoring to the entry that waits for the digest (docs/adr/0027).
        importService.importFeed("example", getClass().getResourceAsStream("/feeds/teamtailor-locations.rss"));

        assertThat(jdbc.queryForList("SELECT DISTINCT company FROM postings", String.class))
                .containsExactly("Example Company");
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(jdbc.queryForList("SELECT DISTINCT company FROM pending_notifications", String.class))
                        .containsExactly("Example Company"));
    }

    @Test
    void thePlaceAndTheRemoteStatusAreStoredWithThePosting() {
        importService.importFeed("example", getClass().getResourceAsStream("/feeds/teamtailor-locations.rss"));

        assertThat(jdbc.queryForObject(
                "SELECT array_to_string(countries, ',') FROM postings WHERE title = 'Java Developer in Sweden or Germany'",
                String.class)).isEqualTo("germany,Sweden");
        assertThat(jdbc.queryForObject(
                "SELECT remote FROM postings WHERE title = 'Remote Java Engineer based in Germany'", Boolean.class))
                .isTrue();
        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM postings WHERE remote", Long.class)).isEqualTo(1);
    }
}
