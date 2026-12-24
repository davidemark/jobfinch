package com.davidemark.jobsearch.ingestion;

import java.util.List;
import org.springframework.modulith.events.Externalized;

/**
 * Published when a new posting has been stored. It is part of the public API of the
 * ingestion module (docs/adr/0012): other modules react to it without reading
 * ingestion's data, so it carries what they need. Its fields are a contract.
 *
 * <p>The description is plain text, not the HTML of the feed (docs/adr/0016).
 *
 * <p>It is also sent to Kafka (docs/adr/0020), to the topic {@code postings.stored}, with the
 * posting id as the message key, so the events of one posting stay in order. The message is the
 * JSON of this record. The matching module reads it from there. Because other readers may
 * appear, the field names are a contract: do not rename or remove one without care.
 *
 * <p>{@code countries} and {@code remote} were added later (docs/adr/0025). A message sent before
 * has neither: it reads as no country and not remote, which means "unknown" and is kept.
 * {@code company} was added by record 0027; an older message has none (null).
 */
@Externalized("postings.stored::#{#this.postingId()}")
public record PostingStored(Long postingId, String title, String description, String url,
        List<String> countries, boolean remote, String company) {

    public PostingStored {
        countries = countries == null ? List.of() : List.copyOf(countries);
    }

    /** A posting with no country and not remote, for tests and old messages. */
    public PostingStored(Long postingId, String title, String description, String url) {
        this(postingId, title, description, url, List.of(), false, null);
    }

    /** Without a company, for the code and the messages that came before record 0027. */
    public PostingStored(Long postingId, String title, String description, String url,
            List<String> countries, boolean remote) {
        this(postingId, title, description, url, countries, remote, null);
    }
}
