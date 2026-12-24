package com.davidemark.jobsearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.davidemark.jobsearch.ingestion.service.PostingImportService;
import com.davidemark.jobsearch.matching.repository.ScoreRepository;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

/**
 * The same path as {@link PostingPipelineTests}, but with the profile {@code no-kafka}
 * (docs/adr/0023): the event is handled inside the application.
 *
 * WHAT IT PROVES: with the profile, the postings are still scored for every user, and no part
 * of Kafka is started.
 * WHY IT EXISTS: this way of running is used on a small computer, and nothing else would notice
 * if it broke, because every other test runs with Kafka.
 */
@SpringBootTest
@ActiveProfiles("no-kafka")
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "jobsearch.profiles-dir=src/test/resources/profiles")
class NoKafkaPipelineTests {

    @Autowired
    PostingImportService importService;

    @Autowired
    ScoreRepository scores;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ApplicationContext context;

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
    void importingAFeedScoresEachPostingForEachUserWithoutKafka() {
        importService.importFeed("example", getClass().getResourceAsStream("/feeds/teamtailor-sample.rss"));

        // 3 postings x 2 valid profiles = 6 scores, as in the test with Kafka.
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(scores.count()).isEqualTo(6));
        assertThat(jdbc.queryForList("SELECT DISTINCT user_id FROM scores ORDER BY user_id", String.class))
                .containsExactly("user-a", "user-b");
    }

    @Test
    void noKafkaPartIsStarted() {
        // The Kafka sender and the listener machinery must not exist, so nothing tries to
        // reach a broker.
        assertThat(context.getBeanNamesForType(org.springframework.kafka.core.KafkaTemplate.class)).isEmpty();
        assertThat(context.containsBean("kafkaListenerContainerFactory")).isFalse();
    }
}
