package com.davidemark.jobsearch.notification.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.davidemark.jobsearch.notification.dto.Digest;
import com.davidemark.jobsearch.notification.model.PendingNotification;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

/**
 * The text of the digest, with the real message files and no Spring context: the composer is
 * only words and order, so nothing needs to be started or mocked (docs/adr/0015).
 */
class DigestComposerTests {

    private final DigestComposer composer = new DigestComposer(messages());

    private static ResourceBundleMessageSource messages() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("notification/messages");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);
        return source;
    }

    private static PendingNotification entry(long postingId, String title, int score, String why) {
        return new PendingNotification("user-a", postingId, title, "https://example.com/" + postingId, score, why);
    }

    @Test
    void writesTheDigestInTheGivenOrderWithReasonsAndLinks() {
        // WHAT IT PROVES: the whole text, exactly: numbering, score, reasons and link of each posting.
        Digest digest = composer.compose(List.of(
                entry(2, "Best", 15, "Java +10 (title), Kafka +3"),
                entry(1, "Minor", 8, "Java +5")), "en");

        assertThat(digest.subject()).isEqualTo("[JobFinch] - 2 new job postings that match your skills");
        assertThat(digest.body()).isEqualTo("""
                These postings reached your threshold, best first.

                1. Best (score 15)
                   Why: Java +10 (title), Kafka +3
                   https://example.com/2

                2. Minor (score 8)
                   Why: Java +5
                   https://example.com/1

                Sent by your job radar.
                """);
    }

    @Test
    void usesTheSingularForOnePosting() {
        assertThat(composer.compose(List.of(entry(1, "Only", 8, "Java +5")), "en").subject())
                .isEqualTo("[JobFinch] - 1 new job posting that matches your skills");
    }

    @Test
    void aTitleWithBracesIsWrittenAsIs() {
        // WHY: titles come from outside; they are values, never part of the message pattern.
        Digest digest = composer.compose(List.of(entry(1, "Dev {0} 'senior'", 8, "Java +5")), "en");

        assertThat(digest.body()).contains("1. Dev {0} 'senior' (score 8)");
    }

    @Test
    void aLanguageFileChangesItsKeysAndTheOthersFallBackToEnglish() {
        // WHAT IT PROVES: adding a language is adding a file, and a partial translation still works.
        // "xx" is a made-up language of the tests (src/test/resources/notification).
        Digest digest = composer.compose(List.of(entry(1, "Only", 8, "Java +5")), "xx");

        assertThat(digest.subject()).isEqualTo("[xx] one posting");
        assertThat(digest.body()).startsWith("[xx] best first\n\n1. Only (score 8)");
        assertThat(digest.body()).endsWith("Sent by your job radar.\n");
    }

    @Test
    void anUnknownOrMissingLanguageGivesEnglish() {
        // WHY: the computer's own language must never decide the text, and a typo must not break the digest.
        List<PendingNotification> entries = List.of(entry(1, "Only", 8, "Java +5"));

        assertThat(composer.compose(entries, "zz").subject()).isEqualTo("[JobFinch] - 1 new job posting that matches your skills");
        assertThat(composer.compose(entries, null).subject()).isEqualTo("[JobFinch] - 1 new job posting that matches your skills");
    }

    @Test
    void theHtmlHasTheLogoTheEntriesAndTheLinks() {
        // WHAT IT PROVES: the HTML version has the same postings in the same order, the logo by its
        // content id, and a clickable link; the plain text stays as before.
        Digest digest = composer.compose(List.of(entry(2, "Best", 15, "Java +10"), entry(1, "Minor", 8, "Java +5")), "en");

        assertThat(digest.html()).contains("src=\"cid:jobfinch-logo\"", "Score 15", "Why: Java +10",
                "<a href=\"https://example.com/2\"");
        assertThat(digest.html().indexOf("Best")).isLessThan(digest.html().indexOf("Minor"));
    }

    @Test
    void theHtmlEscapesWhatComesFromTheFeed() {
        // WHY: titles and reasons are written by other people. A "<script>" or a quote must show as text.
        Digest digest = composer.compose(List.of(entry(1, "<script>alert(1)</script> & \"Co\"", 8, "<b>x</b>")), "en");

        assertThat(digest.html()).doesNotContain("<script>", "<b>x</b>")
                .contains("&lt;script&gt;alert(1)&lt;/script&gt; &amp; &quot;Co&quot;", "&lt;b&gt;x&lt;/b&gt;");
    }

    @Test
    void onlyWebLinksBecomeClickable() {
        // WHY: a feed must not be able to put a "javascript:" link in an email.
        PendingNotification bad = new PendingNotification("user-a", 3L, "Bad", "javascript:alert(1)", 8, "Java +5");

        Digest digest = composer.compose(List.of(bad), "en");

        assertThat(digest.html()).doesNotContain("javascript:", "<a href");
    }

    @Test
    void showsTheCompanyAfterTheTitleInTextAndHtml() {
        // WHAT IT PROVES: "Title · Company" in the plain text and in the HTML (docs/adr/0027).
        PendingNotification withCompany = new PendingNotification("user-a", 1L, "DevOps Engineer",
                "https://example.com/1", 8, "Java +5", "Acme & Sons");

        Digest digest = composer.compose(List.of(withCompany), "en");

        assertThat(digest.body()).contains("1. DevOps Engineer \u00b7 Acme & Sons (score 8)");
        assertThat(digest.html()).contains("1. DevOps Engineer &middot; Acme &amp; Sons");
    }

    @Test
    void showsNoDotWhenTheCompanyIsUnknownOrEmpty() {
        // WHY: "DevOps Engineer ·" with nothing after the dot would look like a mistake.
        PendingNotification none = new PendingNotification("user-a", 1L, "No company", "https://example.com/1", 8, "x");
        PendingNotification blank = new PendingNotification("user-a", 2L, "Blank company", "https://example.com/2", 8, "x", "  ");

        Digest digest = composer.compose(List.of(none, blank), "en");

        assertThat(digest.body()).contains("1. No company (score 8)", "2. Blank company (score 8)")
                .doesNotContain("\u00b7");
        assertThat(digest.html()).doesNotContain("&middot;");
    }
}
