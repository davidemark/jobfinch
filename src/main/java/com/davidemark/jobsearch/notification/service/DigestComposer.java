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
                    position++, entry.getTitle(), entry.getScore(), entry.getExplanation(), entry.getUrl()
            }, locale)).append("\n\n");
        }
        body.append(messages.getMessage("digest.footer", null, locale)).append('\n');
        return new Digest(subject, body.toString());
    }
}
