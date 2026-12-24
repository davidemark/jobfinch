package com.davidemark.jobsearch;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.events.IncompleteEventPublications;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Sends again the events that did not finish, and tells loudly when one stays stuck
 * (docs/adr/0024).
 *
 * <p>WHY: Spring Modulith saves every event in the table {@code event_publication} before it is
 * handled, and marks it finished afterwards. An event that did not finish, for example because
 * Kafka was down when it was sent or a listener failed, stays in the table. By default it would
 * be sent again only at the next start of the application. Here it is sent again every few
 * minutes. This is safe because the readers are idempotent (docs/adr/0020).
 *
 * <p>This class is in the root package on purpose: it is about the events of every module, and
 * belongs to none of them.
 */
@Component
class StuckEventsRetry {

    private static final Logger log = LoggerFactory.getLogger(StuckEventsRetry.class);

    private final IncompleteEventPublications incomplete;
    private final JdbcTemplate jdbc;
    private final Duration retryAfter;
    private final Duration alertAfter;

    StuckEventsRetry(IncompleteEventPublications incomplete, JdbcTemplate jdbc,
            @Value("${jobsearch.events.retry-after}") Duration retryAfter,
            @Value("${jobsearch.events.alert-after}") Duration alertAfter) {
        this.incomplete = incomplete;
        this.jdbc = jdbc;
        this.retryAfter = retryAfter;
        this.alertAfter = alertAfter;
    }

    @Scheduled(fixedDelayString = "${jobsearch.events.retry-interval}",
            initialDelayString = "${jobsearch.events.retry-interval}")
    void run() {
        try {
            incomplete.resubmitIncompletePublicationsOlderThan(retryAfter);
        } catch (RuntimeException e) {
            // The check below must still run: that is how a person finds out.
            log.error("Could not send the unfinished events again: {}", e.toString());
        }
        warnAboutStuckEvents();
    }

    /** Writes one ERROR when events are still not finished after the alert time. */
    void warnAboutStuckEvents() {
        Map<String, Object> row = jdbc.queryForMap(
                "SELECT count(*) AS n, min(publication_date) AS oldest FROM event_publication "
                        + "WHERE completion_date IS NULL AND publication_date < now() - (? * interval '1 second')",
                alertAfter.toSeconds());
        long stuck = ((Number) row.get("n")).longValue();
        if (stuck == 0) {
            return;
        }
        List<String> listeners = jdbc.queryForList(
                "SELECT DISTINCT listener_id FROM event_publication WHERE completion_date IS NULL", String.class);
        log.error("{} events are still not finished after {}; the oldest was published at {}. "
                + "Listeners: {}. Look at the table event_publication (rows without a completion_date).",
                stuck, alertAfter, row.get("oldest"), listeners);
    }
}
