package com.davidemark.jobsearch.notification.service;

import com.davidemark.jobsearch.notification.dto.Digest;
import com.davidemark.jobsearch.notification.model.PendingNotification;
import java.util.List;
import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

/**
 * Writes the text of a digest. The words come from the message files, one per language
 * (docs/adr/0015); this class only decides the order and fills in the values.
 */
@Component
public class DigestComposer {

    /** The name by which the HTML refers to the logo that the sender attaches. */
    public static final String LOGO_CONTENT_ID = "jobfinch-logo";

    private final MessageSource messages;

    public DigestComposer(MessageSource messages) {
        this.messages = messages;
    }

    /**
     * @param entries  the postings to include, already in the order to show them
     * @param language a language tag such as "en"; an unknown one gives English
     */
    public Digest compose(List<PendingNotification> entries, String language) {
        Locale locale = Locale.forLanguageTag(language == null ? "en" : language);
        String subject = messages.getMessage("digest.subject", new Object[] {entries.size()}, locale);

        StringBuilder body = new StringBuilder(messages.getMessage("digest.intro", null, locale)).append("\n\n");
        int position = 1;
        for (PendingNotification entry : entries) {
            body.append(messages.getMessage("digest.entry", new Object[] {
                    position++, withCompany(entry), entry.getScore(), entry.getExplanation(), entry.getUrl()
            }, locale)).append("\n\n");
        }
        body.append(messages.getMessage("digest.footer", null, locale)).append('\n');
        return new Digest(subject, body.toString(), html(entries, locale));
    }

    /** The same digest as HTML, with the logo (shown by the sender as an inline image, cid:jobfinch-logo). */
    private String html(List<PendingNotification> entries, Locale locale) {
        StringBuilder html = new StringBuilder("""
                <!DOCTYPE html>
                <html><body style="margin:0;padding:16px;background:#f6f4ef;font-family:Arial,Helvetica,sans-serif;color:#2b2420">
                <div style="max-width:560px;margin:0 auto;background:#ffffff;border-radius:8px;padding:20px">
                <img src="cid:%s" alt="JobFinch" width="88" height="80" style="display:block;margin:0 auto 12px;image-rendering:pixelated">
                """.formatted(LOGO_CONTENT_ID));
        html.append("<p style=\"margin:0 0 16px\">")
                .append(escape(messages.getMessage("digest.intro", null, locale))).append("</p>\n");
        int position = 1;
        for (PendingNotification entry : entries) {
            html.append("<div style=\"border-top:1px solid #e6e0d4;padding:12px 0\">\n<div style=\"font-weight:bold\">")
                    .append(position++).append(". ").append(escape(entry.getTitle()))
                    .append(entry.getCompany() == null || entry.getCompany().isBlank() ? ""
                            : " &middot; " + escape(entry.getCompany().trim()))
                    .append("</div>\n")
                    .append("<div style=\"color:#6b5d50;font-size:13px\">")
                    .append(escape(messages.getMessage("digest.html.score", new Object[] {entry.getScore()}, locale)))
                    .append("</div>\n<div style=\"font-size:14px;margin:4px 0\">")
                    .append(escape(messages.getMessage("digest.html.why", new Object[] {entry.getExplanation()}, locale)))
                    .append("</div>\n");
            if (isWebLink(entry.getUrl())) {
                html.append("<a href=\"").append(escape(entry.getUrl())).append("\" style=\"color:#b86e00\">")
                        .append(escape(messages.getMessage("digest.html.open", null, locale))).append("</a>\n");
            }
            html.append("</div>\n");
        }
        html.append("<p style=\"margin:16px 0 0;color:#6b5d50;font-size:12px\">")
                .append(escape(messages.getMessage("digest.footer", null, locale))).append("</p>\n</div>\n</body></html>\n");
        return html.toString();
    }

    /** "Title · Company"; just the title when the company is unknown (docs/adr/0027). */
    private static String withCompany(PendingNotification entry) {
        String company = entry.getCompany();
        return company == null || company.isBlank() ? entry.getTitle() : entry.getTitle() + " \u00b7 " + company.trim();
    }

    /** Only http and https links become clickable: a feed must not be able to put "javascript:" in a mail. */
    private static boolean isWebLink(String url) {
        return url != null && (url.startsWith("https://") || url.startsWith("http://"));
    }

    /** Titles and reasons come from outside, so every character with a meaning in HTML is replaced. */
    static String escape(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
