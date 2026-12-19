package com.davidemark.jobsearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.davidemark.jobsearch.ingestion.PostingStored;
import com.davidemark.jobsearch.ingestion.service.PostingImportService;
import com.davidemark.jobsearch.matching.model.Score;
import com.davidemark.jobsearch.matching.repository.ScoreRepository;
import java.io.InputStream;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.json.JsonMapper;

/**
 * The whole path from a feed to the scores: import, event, listener in another module,
 * scores in the database (docs/adr/0011 and 0012). Real PostgreSQL, real events, no mocks.
 *
 * The listener runs after the commit and asynchronously, so the tests wait for the result
 * instead of checking at once.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "jobsearch.profiles-dir=src/test/resources/profiles")
class PostingPipelineTests {

    @Autowired
    PostingImportService importService;

    @Autowired
    ScoreRepository scores;

    @Autowired
    KafkaTemplate<String, byte[]> kafka;

    @Autowired
    JsonMapper json;

    @Autowired
    JdbcTemplate jdbc;

    private InputStream sample() {
        return getClass().getResourceAsStream("/feeds/teamtailor-sample.rss");
    }

    private InputStream dirty() {
        return getClass().getResourceAsStream("/feeds/teamtailor-dirty-html.rss");
    }

    private void waitForEventsToBeHandled() {
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                // The list is shown when it fails, so it is clear which event is stuck.
                assertThat(jdbc.queryForList(
                        "SELECT listener_id, event_type, serialized_event FROM event_publication "
                                + "WHERE completion_date IS NULL")).isEmpty());
    }

    @AfterEach
    void cleanUp() {
        waitForEventsToBeHandled();
        jdbc.update("DELETE FROM pending_notifications");
        jdbc.update("DELETE FROM scores");
        jdbc.update("DELETE FROM postings");
        jdbc.update("DELETE FROM event_publication");
    }

    @Test
    void importingAFeedScoresEachPostingForEachUser() {
        // WHAT IT PROVES: ingestion and matching work together without knowing each other.
        // 3 postings x 2 valid profiles = 6 scores; the broken profile is skipped.
        importService.importFeed("example", sample());

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(scores.count()).isEqualTo(6));
        assertThat(jdbc.queryForList("SELECT DISTINCT user_id FROM scores ORDER BY user_id", String.class))
                .containsExactly("user-a", "user-b");
    }

    @Test
    void theScoreCarriesTheReasons() {
        importService.importFeed("example", sample());
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(scores.count()).isEqualTo(6));

        List<Score> reported = scores.findByUserIdAndMeetsThresholdTrueOrderByScoreDesc("user-a");

        assertThat(reported).hasSize(1);
        assertThat(reported.get(0).getScore()).isEqualTo(13);
        assertThat(reported.get(0).getExplanation()).isEqualTo("Java +10 (title), Kafka +3");
        assertThat(scores.findByUserIdAndMeetsThresholdTrueOrderByScoreDesc("user-b")).isEmpty();
    }

    @Test
    void aPostingThatReachesTheThresholdIsQueuedForTheDigest() {
        // WHAT IT PROVES: the whole chain across three modules: ingestion announces the posting,
        // matching scores it and announces the good one, notification queues it for the digest.
        // Only user-a reaches a threshold; user-b has nothing queued.
        importService.importFeed("example", sample());

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM pending_notifications", Integer.class)).isEqualTo(1));
        var row = jdbc.queryForMap("SELECT * FROM pending_notifications");
        assertThat(row.get("user_id")).isEqualTo("user-a");
        assertThat(row.get("title")).isEqualTo("Backend Developer (Java)");
        assertThat(row.get("url")).isEqualTo("https://careers.example.com/jobs/1-backend-developer");
        assertThat(row.get("score")).isEqualTo(13);
        assertThat(row.get("explanation")).isEqualTo("Java +10 (title), Kafka +3");
        assertThat(row.get("sent_at")).isNull();
    }

    @Test
    void scoringReadsTheTextAndNotTheHtml() {
        // WHAT IT PROVES: the cleaning of the description changes the score (docs/adr/0016). user-a
        // wants Java (5) and Kafka (3), threshold 8.
        // - "Office Assistant" has the words only in a link address and a class name: no points.
        //   With the raw HTML it would have scored 8 and been reported.
        // - "Data Engineer" writes "Ka&#102;ka and&nbsp;Java": with the text it scores 8 and is
        //   reported. With the raw HTML it would have scored 5 and been missed.
        importService.importFeed("dirty", dirty());

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(scores.count()).isEqualTo(4));
        List<Score> reported = scores.findByUserIdAndMeetsThresholdTrueOrderByScoreDesc("user-a");
        assertThat(reported).hasSize(1);
        assertThat(reported.get(0).getScore()).isEqualTo(8);
        assertThat(reported.get(0).getExplanation()).contains("Java +5").contains("Kafka +3");
        assertThat(jdbc.queryForObject("SELECT score FROM scores s JOIN postings p ON p.id = s.posting_id "
                + "WHERE p.title = 'Office Assistant' AND s.user_id = 'user-a'", Integer.class)).isZero();
        // The original is kept next to the text.
        assertThat(jdbc.queryForObject("SELECT description FROM postings WHERE title = 'Office Assistant'",
                String.class)).contains("https://example.com/java-meetup");
        assertThat(jdbc.queryForObject("SELECT description_text FROM postings WHERE title = 'Office Assistant'",
                String.class)).isEqualTo("Join our friendly team. Read more\n\nWelcome");
    }

    @Test
    void aMessageDeliveredTwiceScoresOnlyOnce() throws Exception {
        // WHAT IT PROVES: the Kafka listener is idempotent. WHY: Kafka delivers at least once, so
        // after a failure the same message can arrive twice. It must not create duplicate scores
        // or two entries for the digest (docs/adr/0012 and 0020).
        byte[] message = json.writeValueAsBytes(
                new PostingStored(9999L, "Java Developer", "Kafka", "https://example.com/jobs/9999"));
        byte[] sentinel = json.writeValueAsBytes(
                new PostingStored(10000L, "Office Assistant", "Welcome", "https://example.com/jobs/10000"));

        kafka.send("postings.stored", "9999", message).get();
        kafka.send("postings.stored", "9999", message).get();
        // Messages with the same key are read in order. When the last one is handled, the two
        // copies before it were handled too, so the check below does not depend on timing.
        kafka.send("postings.stored", "9999", sentinel).get();

        // 2 postings x 2 valid profiles
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(scores.count()).isEqualTo(4));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM scores WHERE posting_id = 9999", Integer.class))
                .isEqualTo(2);
        // The same must hold for what is queued for the digest: one entry, not two.
        assertThat(jdbc.queryForObject("SELECT count(*) FROM pending_notifications", Integer.class)).isEqualTo(1);
    }
}
