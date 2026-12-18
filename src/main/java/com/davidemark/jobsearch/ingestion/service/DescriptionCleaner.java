package com.davidemark.jobsearch.ingestion.service;

import java.util.Set;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.select.NodeTraversor;
import org.jsoup.select.NodeVisitor;
import org.springframework.stereotype.Component;

/**
 * Turns the HTML description of a posting into plain text (docs/adr/0016).
 *
 * <p>Tags are removed and entities decoded ("&amp;nbsp;" becomes a space, "C&amp;#43;&amp;#43;" becomes
 * "C++"). Script, style and comments are dropped. Paragraphs, list items and line breaks stay as
 * line breaks, so the text is still readable. Links keep their words and lose their address: the
 * address of a posting is a separate field. jsoup reads the HTML the way a browser does, so broken
 * markup does not make it fail.
 */
@Component
public class DescriptionCleaner {

    /** Elements that end a paragraph: they are followed by an empty line. */
    private static final Set<String> PARAGRAPHS =
            Set.of("p", "h1", "h2", "h3", "h4", "h5", "h6", "ul", "ol", "table", "blockquote", "pre");

    /** Elements that start a new line. */
    private static final Set<String> LINES =
            Set.of("div", "section", "article", "header", "footer", "tr", "li", "dl", "dt", "dd");

    /**
     * @param html the description as the feed sent it, or null
     * @return plain text, or null if there was no description
     */
    public String toText(String html) {
        if (html == null) {
            return null;
        }
        Document document = Jsoup.parse(html);
        document.select("script, style").remove();

        StringBuilder text = new StringBuilder();
        NodeTraversor.traverse(new NodeVisitor() {
            @Override
            public void head(Node node, int depth) {
                if (node instanceof TextNode textNode) {
                    text.append(textNode.text());
                } else if (node instanceof Element element) {
                    String name = element.normalName();
                    if (name.equals("br")) {
                        text.append('\n');
                    } else if (name.equals("li")) {
                        endLines(text, 1);
                        text.append("- ");
                    } else if (PARAGRAPHS.contains(name)) {
                        endLines(text, 2);
                    } else if (LINES.contains(name)) {
                        endLines(text, 1);
                    }
                }
            }

            @Override
            public void tail(Node node, int depth) {
                if (node instanceof Element element) {
                    String name = element.normalName();
                    if (PARAGRAPHS.contains(name)) {
                        endLines(text, 2);
                    } else if (LINES.contains(name)) {
                        endLines(text, 1);
                    }
                }
            }
        }, document.body());
        return tidy(text.toString());
    }

    /** Makes sure the text so far ends with the wanted number of line breaks, without adding more. */
    private static void endLines(StringBuilder text, int wanted) {
        if (text.isEmpty()) {
            return;
        }
        int present = 0;
        for (int i = text.length() - 1; i >= 0 && text.charAt(i) == '\n'; i--) {
            present++;
        }
        text.append("\n".repeat(Math.max(0, wanted - present)));
    }

    /** One space between words, no spaces around lines, at most one empty line in a row. */
    private static String tidy(String text) {
        String[] lines = text.replace('\u00a0', ' ').split("\n", -1);
        StringBuilder result = new StringBuilder();
        for (String line : lines) {
            result.append(line.replaceAll("[ \t]+", " ").strip()).append('\n');
        }
        return result.toString().replaceAll("\n{3,}", "\n\n").strip();
    }
}
