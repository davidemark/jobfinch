package com.davidemark.jobsearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.davidemark.jobsearch.ingestion.service.PostingImportService;
import com.davidemark.jobsearch.matching.repository.ScoreRepository;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The "posting stored" event on Kafka (docs/adr/0020): the shape of the message, and what
 * the reader does with a message it cannot understand. Real PostgreSQL and real Kafka.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "jobsearch.profiles-dir=src/test/resources/profiles")
class KafkaPostingEventTests {

    private static final String TOPIC = "postings.stored";

    @Autowired
    PostingImportService importService;

    @Autowired
    ScoreRepository scores;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    KafkaTemplate<String, byte[]> kafka;

    @Autowired
    JsonMapper json;

    @Value("${spring.kafka.bootstrap-servers}")
    String bootstrapServers;

    @AfterEach
    void cleanUp() {
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                // The list is shown when it fails, so it is clear which event is stuck.
                assertThat(jdbc.queryForList(
                        "SELECT listener_id, event_type, serialized_event FROM event_publication "
                                + "WHERE completion_date IS NULL")).isEmpty());
        jdbc.update("DELETE FROM pending_notifications");
        jdbc.update("DELETE FROM scores");
        jdbc.update("DELETE FROM postings");
        jdbc.update("DELETE FROM event_publication");
    }

    @Test
    void aStoredPostingIsSentToKafkaWithItsIdAsKeyAndItsFieldsAsJson() {
        // WHAT IT PROVES: the message that other readers will see. WHY: it is a contract
        // (docs/adr/0020). The key keeps the events of one posting in order; the JSON field names
        // must not change by accident.
        importService.importFeed("example", getClass().getResourceAsStream("/feeds/teamtailor-sample.rss"));
        List<String> ids = jdbc.queryForList("SELECT id::text FROM postings", String.class);
        assertThat(ids).hasSize(3);

        Map<String, JsonNode> byKey = new HashMap<>();
        try (KafkaConsumer<String, byte[]> consumer = newConsumer()) {
            consumer.subscribe(List.of(TOPIC));
            await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
                for (ConsumerRecord<String, byte[]> record : consumer.poll(Duration.ofMillis(500))) {
                    if (ids.contains(record.key())) {
                        byKey.put(record.key(), json.readTree(record.value()));
                    }
                }
                assertThat(byKey).containsOnlyKeys(ids);
            });
        }

        JsonNode first = byKey.values().stream()
                .filter(m -> m.get("title").asString().equals("Backend Developer (Java)")).findFirst().orElseThrow();
        assertThat(first.propertyNames()).containsExactlyInAnyOrder("postingId", "title", "description", "url", "countries", "remote", "company");
        assertThat(first.get("url").asString()).isEqualTo("https://careers.example.com/jobs/1-backend-developer");
        assertThat(byKey.get(first.get("postingId").asString())).isEqualTo(first);
    }

    @Test
    void aMessageThatIsNotAPostingGoesToTheDeadLetterTopicAndTheNextOnesAreStillHandled() throws Exception {
        // WHAT IT PROVES: one bad message does not block the topic, and it is kept, not lost.
        // WHY: a message that cannot be read now will not be readable later, so trying it again
        // forever would stop all scoring (docs/adr/0020).
        String badKey = "bad-" + UUID.randomUUID();
        kafka.send(TOPIC, badKey, "this is not json".getBytes(StandardCharsets.UTF_8)).get();

        importService.importFeed("example", getClass().getResourceAsStream("/feeds/teamtailor-sample.rss"));

        // 3 postings x 2 valid profiles (the third profile is broken and skipped).
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(scores.count()).isEqualTo(6));
        try (KafkaConsumer<String, byte[]> consumer = newConsumer()) {
            consumer.subscribe(List.of(TOPIC + ".DLT"));
            List<String> keys = new java.util.ArrayList<>();
            await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
                consumer.poll(Duration.ofMillis(500)).forEach(record -> keys.add(record.key()));
                assertThat(keys).contains(badKey);
            });
        }
    }

    private KafkaConsumer<String, byte[]> newConsumer() {
        return new KafkaConsumer<>(Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers,
                ConsumerConfig.GROUP_ID_CONFIG, "test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class));
    }
}
