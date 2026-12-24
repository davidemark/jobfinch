package com.davidemark.jobsearch;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.TestPropertySource;

/**
 * The settings for a real mail server reach the mail sender (README, "Send real emails").
 *
 * WHAT IT PROVES: the variables MAIL_USERNAME, MAIL_PASSWORD, MAIL_AUTH and MAIL_STARTTLS are
 * used, and the time limits are set. No mail is sent here.
 * WHY IT EXISTS: a wrong name in the settings would be seen only when a real server refuses the
 * login, and the test of Mailpit cannot show it.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {
        "jobsearch.profiles-dir=src/test/resources/profiles",
        "MAIL_USERNAME=the-user", "MAIL_PASSWORD=the-password", "MAIL_AUTH=true", "MAIL_STARTTLS=true" })
class MailSettingsTests {

    @Autowired
    JavaMailSenderImpl sender;

    @Test
    void theLoginAndTheEncryptionAreSetFromTheVariables() {
        Properties mail = sender.getJavaMailProperties();

        assertThat(sender.getUsername()).isEqualTo("the-user");
        assertThat(sender.getPassword()).isEqualTo("the-password");
        assertThat(mail.getProperty("mail.smtp.auth")).isEqualTo("true");
        assertThat(mail.getProperty("mail.smtp.starttls.enable")).isEqualTo("true");
        assertThat(mail.getProperty("mail.smtp.starttls.required")).isEqualTo("true");
    }

    @Test
    void theTimeLimitsAreSet() {
        Properties mail = sender.getJavaMailProperties();

        assertThat(mail.getProperty("mail.smtp.connectiontimeout")).isEqualTo("10000");
        assertThat(mail.getProperty("mail.smtp.timeout")).isEqualTo("20000");
    }
}
