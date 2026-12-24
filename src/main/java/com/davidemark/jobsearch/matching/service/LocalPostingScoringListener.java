package com.davidemark.jobsearch.matching.service;

import com.davidemark.jobsearch.ingestion.PostingStored;
import org.springframework.context.annotation.Profile;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Receives the "posting stored" event inside the application, with no Kafka (docs/adr/0023).
 * It is used only with the profile {@code no-kafka}, for a small computer that cannot spare the
 * memory of a broker.
 *
 * Spring Modulith stores the event in the database before the listener runs and marks it
 * finished when the listener ends without an error. An event that did not finish, for example
 * because the application stopped, is sent again at the next start (see the profile in
 * application.yaml). So no posting is lost, which is the same promise as with Kafka.
 */
@Component
@Profile("no-kafka")
class LocalPostingScoringListener {

    private final PostingScoringService scoring;

    LocalPostingScoringListener(PostingScoringService scoring) {
        this.scoring = scoring;
    }

    @ApplicationModuleListener
    void on(PostingStored event) {
        scoring.score(event);
    }
}
