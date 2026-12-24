package com.davidemark.jobsearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.davidemark.jobsearch.ingestion.service.PostingImportService;
import com.davidemark.jobsearch.matching.repository.ScoreRepository;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

/**
 * Events that did not finish (docs/adr/0024): they are sent again, and an old one is reported
 * with an ERROR. Real PostgreSQL and real Kafka.
 *
 * <p>The sender of Kafka gives up after a few seconds here (not after two minutes, the normal
 * time), so a test with a stopped Kafka does not take long. The retry job is not left to run by
 * itself (its interval is one hour): the tests call it, so the timing is known.
 */
@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {
        "jobsearch.profiles-dir=src/test/resources/profiles",
        "jobsearch.events.retry-interval=PT1H",
        "jobsearch.events.retry-after=PT1S",
        "spring.kafka.producer.properties.delivery.timeout.ms=6000",
        "spring.kafka.producer.properties.request.timeout.ms=3000",
        "spring.kafka.producer.properties.max.block.ms=3000" })
class StuckEventsTests {

    @Autowired
    PostingImportService importService;

    @Autowired
    ScoreRepository scores;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    StuckEventsRetry retry;

    @AfterEach
    void cleanUp() {
        // Never leave the broker frozen for the other tests.
        try {
            TestcontainersConfiguration.resumeKafka();
        } catch (RuntimeException alreadyRunning) {
            // The container was not paused: nothing to do.
        }
        jdbc.update("DELETE FROM event_publication WHERE listener_id LIKE 'test.%'");
        await().atMost(Duration.ofSeconds(60)).untilAsserted(() ->
                assertThat(jdbc.queryForList(
                        "SELECT listener_id, event_type, serialized_event FROM event_publication "
                                + "WHERE completion_date IS NULL")).isEmpty());
        jdbc.update("DELETE FROM pending_notifications");
        jdbc.update("DELETE FROM scores");
        jdbc.update("DELETE FROM postings");
        jdbc.update("DELETE FROM event_publication");
    }

    @Test
    void anEventThatStaysUnfinishedForTooLongIsReportedWithAnError(CapturedOutput output) {
        // WHAT IT PROVES: a person can find out that something is stuck, from the log.
        // WHY: before, a stuck event stayed in the table and nobody noticed.
        String listener = "test." + UUID.randomUUID();
        jdbc.update("INSERT INTO event_publication (id, listener_id, event_type, serialized_event, publication_date) "
                + "VALUES (?, ?, 'test.Event', '{}', now() - interval '2 hours')", UUID.randomUUID(), listener);

        retry.warnAboutStuckEvents();

        assertThat(output.getAll()).contains("events are still not finished after PT30M").contains(listener);
    }

    @Test
    void aRecentUnfinishedEventIsNotReported(CapturedOutput output) {
        // WHAT IT PROVES: an event that is simply being handled now does not raise the alarm.
        String listener = "test." + UUID.randomUUID();
        jdbc.update("INSERT INTO event_publication (id, listener_id, event_type, serialized_event, publication_date) "
                + "VALUES (?, ?, 'test.Event', '{}', now())", UUID.randomUUID(), listener);

        retry.warnAboutStuckEvents();

        assertThat(output.getAll()).doesNotContain(listener);
    }

    @Test
    void postingsStoredWhileKafkaIsDownAreScoredAfterKafkaIsBackAndTheEventsAreSentAgain() throws Exception {
        // WHAT IT PROVES: no posting is lost when Kafka is down. The postings are stored, their
        // events stay unfinished, and when Kafka answers again the retry job sends them and the
        // scores appear. WHY: this is the test that docs/adr/0020 promised.
        TestcontainersConfiguration.pauseKafka();
        importService.importFeed("example", getClass().getResourceAsStream("/feeds/teamtailor-sample.rss"));

        // Wait until the sender has given up (its timeouts are short in this class). Without this
        // the sender could still deliver by itself, and the test would prove nothing.
        Thread.sleep(Duration.ofSeconds(12));
        assertThat(scores.count()).isZero();
        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM event_publication WHERE completion_date IS NULL", Long.class)).isEqualTo(3);

        TestcontainersConfiguration.resumeKafka();
        retry.run();

        // 3 postings x 2 valid profiles; the third profile is broken and skipped.
        await().atMost(Duration.ofSeconds(60)).untilAsserted(() -> assertThat(scores.count()).isEqualTo(6));
    }
}
