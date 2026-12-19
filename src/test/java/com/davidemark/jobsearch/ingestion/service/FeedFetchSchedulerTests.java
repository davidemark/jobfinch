package com.davidemark.jobsearch.ingestion.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.support.CronExpression;

/** The default hours of the download (docs/adr/0017), checked without starting anything. */
class FeedFetchSchedulerTests {

    // The same expression as the default of jobsearch.fetch.cron in application.yaml.
    private static final CronExpression DEFAULT = CronExpression.parse("0 0 1/6 * * *");

    @Test
    void downloadsAt01_07_13_and_19() {
        LocalDateTime midnight = LocalDateTime.of(2026, 12, 19, 0, 0);

        LocalDateTime first = DEFAULT.next(midnight);
        LocalDateTime second = DEFAULT.next(first);
        LocalDateTime third = DEFAULT.next(second);
        LocalDateTime fourth = DEFAULT.next(third);
        LocalDateTime fifth = DEFAULT.next(fourth);

        assertThat(first).isEqualTo(midnight.withHour(1));
        assertThat(second).isEqualTo(midnight.withHour(7));
        assertThat(third).isEqualTo(midnight.withHour(13));
        assertThat(fourth).isEqualTo(midnight.withHour(19));
        assertThat(fifth).isEqualTo(midnight.plusDays(1).withHour(1));
    }

    @Test
    void theDownloadOf07EndsBeforeTheDigestOf08() {
        // WHY: the digest (docs/adr/0013, 08:00) should contain what the morning download found.
        LocalDateTime digest = LocalDateTime.of(2026, 12, 19, 8, 0);
        LocalDateTime lastBefore = DEFAULT.next(LocalDateTime.of(2026, 12, 19, 6, 59));

        assertThat(lastBefore).isEqualTo(digest.withHour(7));
        assertThat(lastBefore).isBefore(digest);
    }
}
