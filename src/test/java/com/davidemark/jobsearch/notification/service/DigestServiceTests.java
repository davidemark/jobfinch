package com.davidemark.jobsearch.notification.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.davidemark.jobsearch.TestcontainersConfiguration;
import com.davidemark.jobsearch.matching.UserContacts;
import com.davidemark.jobsearch.notification.MailpitClient;
import com.davidemark.jobsearch.notification.MailpitClient.Mail;
import com.davidemark.jobsearch.notification.MailpitConfiguration;
import com.davidemark.jobsearch.notification.repository.PendingNotificationRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The digest from the pending entries to the mailbox (docs/adr/0013): real PostgreSQL, real
 * profile files and, for the happy path, a real SMTP server (Mailpit). The failure cases use a small
 * hand-written sender, because a real server cannot be made to refuse one user and not another.
 */
@SpringBootTest
@Import({TestcontainersConfiguration.class, MailpitConfiguration.class})
@TestPropertySource(properties = "jobsearch.profiles-dir=src/test/resources/digest-profiles")
class DigestServiceTests {

    @Autowired
    DigestService digests;

    @Autowired
    PendingNotificationRepository pending;

    @Autowired
    UserContacts contacts;

    @Autowired
    DigestComposer composer;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    TransactionTemplate transaction;

    final MailpitClient mailbox = new MailpitClient();

    @BeforeEach
    void startClean() {
        clean();
    }

    @AfterEach
    void leaveClean() {
        // The database is shared with the other test classes, which count their own rows.
        clean();
    }

    private void clean() {
        jdbc.update("DELETE FROM pending_notifications");
        mailbox.deleteAll();
    }

    private void queue(String user, long postingId, String title, int score) {
        // In the application the event listener provides the transaction that this insert needs.
        transaction.executeWithoutResult(status -> pending.insertIfAbsent(user, postingId, title,
                "https://example.com/jobs/" + postingId, score, "Java +" + score));
    }

    private int unsent(String user) {
        return pending.findByUserIdAndSentAtIsNullOrderByScoreDescIdAsc(user).size();
    }

    @Test
    void sendsOneEmailPerUserWithTheirPostingsBestFirst() {
        // WHAT IT PROVES: the real path to a real SMTP server. One message per user, with only that
        // user's postings, the best first, and everything sent is marked as sent.
        queue("user-en", 1, "Minor Role", 8);
        queue("user-en", 2, "Best Role", 15);
        queue("user-xx", 3, "Other Role", 9);

        int sent = digests.sendDigests();

        assertThat(sent).isEqualTo(2);
        List<Mail> mails = mailbox.messages();
        assertThat(mails).extracting(Mail::to).containsExactlyInAnyOrder("user-en@example.com", "user-xx@example.com");
        Mail english = mails.stream().filter(m -> m.to().equals("user-en@example.com")).findFirst().orElseThrow();
        assertThat(english.subject()).isEqualTo("[JobFinch] - 2 new job postings that match your skills");
        assertThat(english.text()).contains("Best Role", "Minor Role", "https://example.com/jobs/2")
                .doesNotContain("Other Role");
        assertThat(english.text().indexOf("Best Role")).isLessThan(english.text().indexOf("Minor Role"));
        // The same digest as HTML, with the logo inside the email (a real SMTP server, so the whole MIME path runs).
        assertThat(english.html()).contains("Best Role", "cid:jobfinch-logo");
        assertThat(english.inlineImages()).isEqualTo(1);
        assertThat(unsent("user-en")).isZero();
        assertThat(unsent("user-xx")).isZero();
    }

    @Test
    void writesTheDigestInTheLanguageOfTheProfile() {
        queue("user-xx", 3, "Other Role", 9);

        digests.sendDigests();

        Mail mail = mailbox.messages().get(0);
        assertThat(mail.subject()).isEqualTo("[xx] one posting");
        assertThat(mail.text()).contains("[xx] best first", "Other Role");
    }

    @Test
    void whatWasSentIsNotSentAgain() {
        // WHAT IT PROVES: running the job twice does not repeat a digest, and a new posting
        // arriving later goes in the next one.
        queue("user-en", 1, "First Role", 8);
        digests.sendDigests();
        assertThat(digests.sendDigests()).isZero();
        queue("user-en", 2, "Second Role", 9);
        digests.sendDigests();

        List<Mail> mails = mailbox.messages();
        assertThat(mails).hasSize(2);
        assertThat(mails).filteredOn(m -> m.text().contains("First Role")).hasSize(1);
        assertThat(mails).filteredOn(m -> m.text().contains("Second Role")).hasSize(1);
    }

    @Test
    void keepsTheEntriesOfAUserWithoutAnAddress() {
        // WHY: a profile without an address, or a missing one, loses nothing: the entries wait.
        queue("user-noaddress", 1, "Role", 8);
        queue("nobody", 2, "Role", 8);

        assertThat(digests.sendDigests()).isZero();

        assertThat(mailbox.messages()).isEmpty();
        assertThat(unsent("user-noaddress")).isEqualTo(1);
        assertThat(unsent("nobody")).isEqualTo(1);
    }

    @Test
    void keepsTheEntriesWhenTheMailServerRefusesAndSendsThemNextTime() {
        // WHAT IT PROVES: an entry is marked as sent only after the server accepted the message.
        queue("user-en", 1, "Role", 8);
        RecordingSender down = new RecordingSender("user-en@example.com");

        int sent = new DigestService(pending, contacts, composer, down, "from@example.com").sendDigests();

        assertThat(sent).isZero();
        assertThat(unsent("user-en")).isEqualTo(1);
        assertThat(digests.sendDigests()).isEqualTo(1);
        assertThat(unsent("user-en")).isZero();
        assertThat(mailbox.messages()).hasSize(1);
    }

    @Test
    void aFailureForOneUserDoesNotStopTheOthers() {
        queue("user-en", 1, "Role", 8);
        queue("user-xx", 2, "Role", 8);
        RecordingSender sender = new RecordingSender("user-en@example.com");

        int sent = new DigestService(pending, contacts, composer, sender, "from@example.com").sendDigests();

        assertThat(sent).isEqualTo(1);
        assertThat(sender.sent).extracting(RecordingSender::firstRecipient).containsExactly("user-xx@example.com");
        assertThat(unsent("user-en")).isEqualTo(1);
        assertThat(unsent("user-xx")).isZero();
    }

    /** Records what it is given and refuses the addresses it was told to refuse. */
    static class RecordingSender extends JavaMailSenderImpl {

        final List<MimeMessage> sent = new ArrayList<>();
        private final Set<String> refused;

        RecordingSender(String... refused) {
            this.refused = Set.of(refused);
        }

        @Override
        public void send(MimeMessage... messages) {
            for (MimeMessage message : messages) {
                if (refused.contains(firstRecipient(message))) {
                    throw new MailSendException("server unavailable");
                }
                sent.add(message);
            }
        }

        static String firstRecipient(MimeMessage message) {
            try {
                return message.getAllRecipients()[0].toString();
            } catch (MessagingException e) {
                throw new IllegalStateException(e);
            }
        }
    }
}
