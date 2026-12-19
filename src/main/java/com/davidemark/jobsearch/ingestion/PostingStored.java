package com.davidemark.jobsearch.ingestion;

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
 */
@Externalized("postings.stored::#{#this.postingId()}")
public record PostingStored(Long postingId, String title, String description, String url) {
}
