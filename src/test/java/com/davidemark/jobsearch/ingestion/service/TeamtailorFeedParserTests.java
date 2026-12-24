package com.davidemark.jobsearch.ingestion.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.davidemark.jobsearch.ingestion.dto.FeedPosting;
import com.davidemark.jobsearch.ingestion.dto.ParsedFeed;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/**
 * Plain unit tests: the parser has no dependencies, so there is nothing to mock and
 * no Spring or database is needed.
 */
class TeamtailorFeedParserTests {

    private final TeamtailorFeedParser parser = new TeamtailorFeedParser();

    private InputStream sample() {
        return getClass().getResourceAsStream("/feeds/teamtailor-sample.rss");
    }

    @Test
    void readsTheValidItemsAndSkipsTheOnesWithoutAnIdentifier() {
        // WHAT IT PROVES: three of the four sample items are valid; the one without a
        // guid is counted as skipped, not stored and not an error.
        ParsedFeed feed = parser.parse(sample());

        assertThat(feed.postings()).hasSize(3);
        assertThat(feed.skipped()).isEqualTo(1);
    }

    @Test
    void readsAllTheFieldsOfAFullItem() {
        // WHAT IT PROVES: each field ends up where it should, and the date is converted
        // to an exact instant (the feed uses +0100, the instant is in UTC).
        FeedPosting first = parser.parse(sample()).postings().get(0);

        assertThat(first.externalId()).isEqualTo("11111111-1111-4111-8111-111111111111");
        assertThat(first.title()).isEqualTo("Backend Developer (Java)");
        assertThat(first.url()).isEqualTo("https://careers.example.com/jobs/1-backend-developer");
        assertThat(first.publishedAt()).isEqualTo(Instant.parse("2026-12-07T10:31:06Z"));
    }

    @Test
    void keepsTheDescriptionAsHtml() {
        // WHAT IT PROVES: the description is not cleaned here. WHY: cleaning is a separate
        // step (see docs/adr/0004), and the parser must not lose information.
        FeedPosting first = parser.parse(sample()).postings().get(0);

        assertThat(first.description()).isEqualTo("<p>We build a payments platform.</p><ul><li>Java</li><li>Kafka</li></ul>");
    }

    @Test
    void acceptsAnItemWithoutDescriptionAndDate() {
        // WHAT IT PROVES: only guid, title and link are required; the rest may be missing.
        FeedPosting second = parser.parse(sample()).postings().get(1);

        assertThat(second.title()).isEqualTo("Support & Success Specialist");
        assertThat(second.description()).isNull();
        assertThat(second.publishedAt()).isNull();
    }

    @Test
    void refusesAFeedThatDeclaresADoctype() {
        // WHAT IT PROVES: a DOCTYPE is rejected. WHY: feeds come from outside, and a DOCTYPE
        // is how an XML external entity (XXE) attack reads local files or calls other servers.
        String hostile = """
                <?xml version="1.0"?>
                <!DOCTYPE rss [<!ENTITY x SYSTEM "file:///etc/hostname">]>
                <rss><channel><item><guid>1</guid><title>&x;</title><link>https://example.com</link></item></channel></rss>
                """;

        assertThatThrownBy(() -> parser.parse(new ByteArrayInputStream(hostile.getBytes(StandardCharsets.UTF_8))))
                .isInstanceOf(FeedParseException.class);
    }

    @Test
    void refusesTextThatIsNotXml() {
        // WHAT IT PROVES: a broken feed gives a clear error, so the caller can log it and
        // go on with the other sources.
        assertThatThrownBy(() -> parser.parse(new ByteArrayInputStream("not xml".getBytes(StandardCharsets.UTF_8))))
                .isInstanceOf(FeedParseException.class);
    }

    @Test
    void readsTheCountriesAndTheRemoteStatus() {
        // WHAT IT PROVES: the places and "fully remote" are read from the feed (docs/adr/0025).
        // A country repeated by two locations counts once; an item with no location has none;
        // only the value "fully" means fully remote ("hybrid", "onsite" and "none" do not).
        var postings = parser.parse(getClass().getResourceAsStream("/feeds/teamtailor-locations.rss")).postings();

        assertThat(postings).extracting(FeedPosting::countries).containsExactly(
                java.util.List.of("Denmark"), java.util.List.of("germany", "Sweden"), java.util.List.of("Germany"),
                java.util.List.of(), java.util.List.of("Singapore"));
        assertThat(postings).extracting(FeedPosting::remote).containsExactly(false, false, true, false, false);
    }

    @Test
    void theCompanyIsTheTitleOfTheFeedNotTheTitleOfAnItem() {
        // WHAT IT PROVES: the items have no company field (only a department), so the name of the
        // company is the title of the feed (docs/adr/0027). Every posting of a feed gets it.
        var postings = parser.parse(getClass().getResourceAsStream("/feeds/teamtailor-locations.rss")).postings();

        assertThat(postings).extracting(FeedPosting::company).containsOnly("Example Company");
    }

    @Test
    void aFeedWithoutATitleGivesNoCompany() {
        // WHY: nothing is shown instead of an empty name.
        String xml = """
                <rss version="2.0"><channel><title>   </title>
                <item><title>Java</title><link>https://x.example/1</link><guid>g1</guid></item>
                </channel></rss>""";

        var postings = parser.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))).postings();

        assertThat(postings).extracting(FeedPosting::company).containsExactly((String) null);
    }
}
