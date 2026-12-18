package com.davidemark.jobsearch.ingestion.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * The cleaning from HTML to plain text (docs/adr/0016). It is a pure function, so no Spring and
 * no mocks: text in, text out. The cases are the ones that made scoring wrong with raw HTML.
 */
class DescriptionCleanerTests {

    private final DescriptionCleaner cleaner = new DescriptionCleaner();

    @Test
    void keepsParagraphsAndListItemsAsLines() {
        // WHAT IT PROVES: the text stays readable, which matters for the email excerpt and for
        // any later reader of the text. Tags go away, the structure stays as line breaks.
        String text = cleaner.toText("<p>We build a payments platform.</p><ul><li>Java</li><li>Kafka</li></ul>");

        assertThat(text).isEqualTo("We build a payments platform.\n\n- Java\n- Kafka");
    }

    @Test
    void decodesEntities() {
        // WHY: "C&#43;&#43;" and "Spring&nbsp;Boot" are the cases where raw HTML hides a skill.
        assertThat(cleaner.toText("<p>Spring&nbsp;Boot, C&#43;&#43; and R&amp;D</p>"))
                .isEqualTo("Spring Boot, C++ and R&D");
    }

    @Test
    void dropsScriptStyleAndComments() {
        // WHY: their content is not text for a reader, and a skill name in it must not count.
        String text = cleaner.toText("<p>Java</p><script>var kafka = 1;</script>"
                + "<style>.python { color: red }</style><!-- php -->");

        assertThat(text).isEqualTo("Java");
    }

    @Test
    void keepsTheWordsOfALinkAndDropsItsAddress() {
        // WHY: a skill name inside an address or an attribute is not mentioned by the posting.
        String text = cleaner.toText("<p>Apply <a href=\"https://example.com/kafka\" class=\"java\">here</a></p>");

        assertThat(text).isEqualTo("Apply here");
    }

    @Test
    void turnsLineBreaksIntoLines() {
        assertThat(cleaner.toText("Line one<br>Line two<br/><br>Line four"))
                .isEqualTo("Line one\nLine two\n\nLine four");
    }

    @Test
    void reducesSpacesAndNewlinesOfTheSource() {
        // WHY: the way the HTML is laid out in the source must not change the text.
        assertThat(cleaner.toText("<p>One\n      two   three</p>\n\n\n<p>Four</p>"))
                .isEqualTo("One two three\n\nFour");
    }

    @Test
    void doesNotFailOnBrokenHtml() {
        // WHAT IT PROVES: unclosed and badly nested tags are read like a browser would, and the
        // words are kept. This is why a parser is used and not regular expressions (docs/adr/0016).
        String text = cleaner.toText("<p>Java <b>and <i>Kafka</p><li>Spring <div>Boot");

        assertThat(text).contains("Java and Kafka").contains("Spring").contains("Boot").doesNotContain("<");
    }

    @Test
    void plainTextStaysAsItIs() {
        assertThat(cleaner.toText("Just some text.")).isEqualTo("Just some text.");
    }

    @Test
    void noDescriptionGivesNoText() {
        // WHY: "no description" and "an empty description" are different and both are kept as they are.
        assertThat(cleaner.toText(null)).isNull();
        assertThat(cleaner.toText("   ")).isEmpty();
    }
}
