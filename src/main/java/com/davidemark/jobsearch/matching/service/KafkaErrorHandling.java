package com.davidemark.jobsearch.matching.service;

import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * What happens when the listener of {@link PostingScoringListener} fails (docs/adr/0020).
 *
 * <p>WHY NOT THE DEFAULT: with the default settings a failed message is tried once and then
 * skipped. A short problem, such as the database being restarted, would then lose postings for
 * good. Here a failed message is tried again five times, one second apart. If it still fails,
 * it is copied to the topic {@code postings.stored.DLT} (a "dead-letter topic"), so it is kept
 * and can be looked at, and the other messages go on.
 *
 * <p>A message that cannot be converted to a posting event is not tried again: it would fail the
 * same way every time. It goes to the dead-letter topic at once.
 */
@Configuration(proxyBeanMethods = false)
@Profile("!no-kafka")
class KafkaErrorHandling {

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> template) {
        // The dead-letter topic has one partition, like the main topic in this setup.
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(template,
                (record, exception) -> new TopicPartition(record.topic() + ".DLT", 0));
        return new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 5));
    }
}
