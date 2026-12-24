package com.davidemark.jobsearch.matching.service;

import java.nio.charset.StandardCharsets;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.stereotype.Component;

/**
 * Writes an ERROR to the log for every message that reached the dead-letter topic
 * (docs/adr/0024). Before this, nobody read that topic, so a posting that could not be scored
 * was lost without a word. It only tells: it does not try the message again, because the error
 * handler already did that several times (see {@link KafkaErrorHandling}). Not used with the
 * profile {@code no-kafka}, which has no such topic.
 */
@Component
@Profile("!no-kafka")
class DeadLetterWatcher {

    private static final Logger log = LoggerFactory.getLogger(DeadLetterWatcher.class);

    @KafkaListener(topics = "postings.stored.DLT", groupId = "dead-letter-watcher")
    void on(ConsumerRecord<String, byte[]> record) {
        String reason = header(record, KafkaHeaders.DLT_EXCEPTION_MESSAGE);
        log.error("Dead letter: the message with key '{}' could not be handled and was kept in {}. Reason: {}",
                record.key(), record.topic(), reason);
    }

    private static String header(ConsumerRecord<String, byte[]> record, String name) {
        Header header = record.headers().lastHeader(name);
        return header == null || header.value() == null ? "unknown"
                : new String(header.value(), StandardCharsets.UTF_8);
    }
}
