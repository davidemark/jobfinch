package com.davidemark.jobsearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.TestPropertySource;

/**
 * A message in the dead-letter topic is reported with an ERROR (docs/adr/0024).
 *
 * WHAT IT PROVES: a posting that could not be handled is not lost in silence.
 * WHY IT EXISTS: before, nothing read the dead-letter topic.
 */
@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "jobsearch.profiles-dir=src/test/resources/profiles")
class DeadLetterWatcherTests {

    @Autowired
    KafkaTemplate<String, byte[]> kafka;

    @Test
    void aMessageThatCannotBeHandledIsReportedFromTheDeadLetterTopic(CapturedOutput output) throws Exception {
        String key = "bad-" + UUID.randomUUID();
        kafka.send("postings.stored", key, "this is not json".getBytes(StandardCharsets.UTF_8)).get();

        await().atMost(Duration.ofSeconds(60)).untilAsserted(() ->
                assertThat(output.getAll()).contains("Dead letter: the message with key '" + key + "'"));
    }
}
