package com.davidemark.jobsearch.notification.service;

import com.davidemark.jobsearch.matching.UserContact;
import com.davidemark.jobsearch.matching.UserContacts;
import com.davidemark.jobsearch.notification.dto.Digest;
import com.davidemark.jobsearch.notification.model.PendingNotification;
import com.davidemark.jobsearch.notification.repository.PendingNotificationRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/**
 * Sends one digest email to each user who has postings waiting (docs/adr/0013).
 *
 * <p>An entry is marked as sent only after the mail server has accepted the message. If sending
 * fails, the entries stay pending and the next run tries again. If the application stops between
 * sending and marking, the next run sends them again: a duplicate is accepted, a loss is not.
 *
 * <p>Sending is not inside a database transaction: a mail server can be slow, and a connection
 * must not be held open while waiting for it.
 */
@Service
public class DigestService {

    private static final Logger log = LoggerFactory.getLogger(DigestService.class);

    private final PendingNotificationRepository pending;
    private final UserContacts contacts;
    private final DigestComposer composer;
    private final JavaMailSender mail;
    private final String from;

    public DigestService(PendingNotificationRepository pending, UserContacts contacts, DigestComposer composer,
            JavaMailSender mail, @Value("${jobsearch.notification.from}") String from) {
        this.pending = pending;
        this.contacts = contacts;
        this.composer = composer;
        this.mail = mail;
        this.from = from;
    }

    /**
     * Sends the digests that are due. A problem with one user never stops the others.
     *
     * @return how many digests were sent
     */
    public int sendDigests() {
        int sent = 0;
        for (String userId : pending.findUserIdsWithUnsent()) {
            try {
                if (sendTo(userId)) {
                    sent++;
                }
            } catch (RuntimeException e) {
                log.warn("Digest for user {} not sent, it will be tried again at the next run: {}", userId,
                        e.getMessage());
            }
        }
        return sent;
    }

    private boolean sendTo(String userId) {
        Optional<UserContact> contact = contacts.contactFor(userId);
        if (contact.isEmpty()) {
            log.warn("User {} has no usable profile or email address: its postings stay pending", userId);
            return false;
        }
        List<PendingNotification> entries = pending.findByUserIdAndSentAtIsNullOrderByScoreDescIdAsc(userId);
        if (entries.isEmpty()) {
            return false;
        }

        Digest digest = composer.compose(entries, contact.get().language());
        MimeMessage message = mail.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(contact.get().email());
            helper.setSubject(digest.subject());
            helper.setText(digest.body(), digest.html());
            helper.addInline(DigestComposer.LOGO_CONTENT_ID, new ClassPathResource("notification/jobfinch-logo.png"));
        } catch (MessagingException e) {
            throw new MailPreparationException(e);
        }
        mail.send(message);

        // Only what was read above: an entry that arrived while sending waits for the next digest.
        pending.markSent(entries.stream().map(PendingNotification::getId).toList(), Instant.now());
        log.info("Digest sent to user {} with {} postings", userId, entries.size());
        return true;
    }
}
