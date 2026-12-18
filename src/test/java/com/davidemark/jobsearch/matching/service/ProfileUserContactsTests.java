package com.davidemark.jobsearch.matching.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.davidemark.jobsearch.matching.UserContact;
import com.davidemark.jobsearch.matching.repository.FileSkillProfileSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Uses real profile files: the question is what the profile contains, so nothing is mocked. */
class ProfileUserContactsTests {

    @TempDir
    Path dir;

    private ProfileUserContacts contacts() {
        return new ProfileUserContacts(new FileSkillProfileSource(dir));
    }

    @Test
    void givesTheAddressAndTheLanguageOfAUser() throws IOException {
        Files.writeString(dir.resolve("user-a.yml"),
                "notification:\n  email: user-a@example.com\n  language: it\nskills: []\n");

        assertThat(contacts().contactFor("user-a")).contains(new UserContact("user-a@example.com", "it"));
    }

    @Test
    void isEmptyWhenTheProfileHasNoAddress() throws IOException {
        Files.writeString(dir.resolve("user-b.yml"), "skills: []\n");

        assertThat(contacts().contactFor("user-b")).isEmpty();
    }

    @Test
    void isEmptyForAnUnknownOrBrokenProfile() throws IOException {
        // WHY: the digest of one user must not fail because of another user's profile.
        Files.writeString(dir.resolve("user-c.yml"), "skills:\n  - name: Java\n    weight: 9\n");

        assertThat(contacts().contactFor("nobody")).isEmpty();
        assertThat(contacts().contactFor("user-c")).isEmpty();
    }
}
