package com.davidemark.jobsearch.matching.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.davidemark.jobsearch.matching.model.SkillProfile;
import com.davidemark.jobsearch.matching.service.InvalidProfileException;
import com.davidemark.jobsearch.matching.service.ProfileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Reads real files from a temporary folder: the point is the file format, so a
 * mock of the file system would prove nothing.
 */
class FileSkillProfileSourceTests {

    @TempDir
    Path dir;

    private FileSkillProfileSource source() {
        return new FileSkillProfileSource(dir);
    }

    private void write(String userId, String yaml) throws IOException {
        Files.writeString(dir.resolve(userId + ".yml"), yaml);
    }

    @Test
    void readsAProfileFromItsFile() throws IOException {
        write("user-a", """
                notification:
                  email: user-a@example.com
                  language: it
                skills:
                  - name: Java
                    weight: 5
                  - name: Spring Boot
                    weight: 4
                    aliases: [spring-boot]
                avoid:
                  - name: PHP
                    weight: 4
                threshold: 8
                """);

        SkillProfile profile = source().profileFor("user-a");

        assertThat(profile.userId()).isEqualTo("user-a");
        assertThat(profile.email()).isEqualTo("user-a@example.com");
        assertThat(profile.language()).isEqualTo("it");
        assertThat(profile.skills()).hasSize(2);
        assertThat(profile.skills().get(1).terms()).containsExactly("Spring Boot", "spring-boot");
        assertThat(profile.avoid()).hasSize(1);
        assertThat(profile.threshold()).isEqualTo(8);
    }

    @Test
    void theExampleProfileInTheRepositoryIsValid() {
        // WHAT IT PROVES: the documented example always matches the real format. WHY: it
        // is the only file a new user has to copy from.
        SkillProfile profile = new FileSkillProfileSource(Path.of("examples"))
                .profileFor("example-user");

        assertThat(profile.skills()).isNotEmpty();
    }

    @Test
    void usesEnglishWhenNoLanguageIsGiven() throws IOException {
        // WHY: the language is optional, and the digest must always have one.
        write("user-g", "notification:\n  email: user-g@example.com\nskills: []\n");

        assertThat(source().profileFor("user-g").language()).isEqualTo("en");
    }

    @Test
    void usesADefaultThresholdWhenMissing() throws IOException {
        write("user-b", "skills:\n  - name: Java\n    weight: 5\n");

        assertThat(source().profileFor("user-b").threshold()).isEqualTo(1);
    }

    @Test
    void reportsAMissingProfile() {
        assertThatThrownBy(() -> source().profileFor("nobody")).isInstanceOf(ProfileNotFoundException.class);
    }

    @Test
    void refusesUserIdsThatAreNotPlainNames() {
        // WHAT IT PROVES: the user id cannot point outside the profiles folder.
        // WHY: it becomes part of a file path.
        assertThatThrownBy(() -> source().profileFor("../secret")).isInstanceOf(InvalidProfileException.class);
        assertThatThrownBy(() -> source().profileFor("a/b")).isInstanceOf(InvalidProfileException.class);
        assertThatThrownBy(() -> source().profileFor("")).isInstanceOf(InvalidProfileException.class);
    }

    @Test
    void rejectsAWeightOutsideTheScale() throws IOException {
        write("user-c", "skills:\n  - name: Java\n    weight: 9\n");

        assertThatThrownBy(() -> source().profileFor("user-c")).isInstanceOf(InvalidProfileException.class);
    }

    @Test
    void rejectsASkillWithoutAWeight() throws IOException {
        write("user-d", "skills:\n  - name: Java\n");

        assertThatThrownBy(() -> source().profileFor("user-d")).isInstanceOf(InvalidProfileException.class);
    }

    @Test
    void rejectsAFileThatIsNotAMapping() throws IOException {
        write("user-e", "- just\n- a list\n");

        assertThatThrownBy(() -> source().profileFor("user-e")).isInstanceOf(InvalidProfileException.class);
    }

    @Test
    void doesNotBuildArbitraryObjectsFromYaml() throws IOException {
        // WHAT IT PROVES: a YAML tag that names a Java class is refused. WHY: profiles are
        // files edited by hand, and a permissive YAML reader can be made to run code.
        write("user-f", "skills: !!javax.script.ScriptEngineManager []\n");

        assertThatThrownBy(() -> source().profileFor("user-f")).isInstanceOf(InvalidProfileException.class);
    }

    @Test
    void listsTheUsersThatHaveAProfile() throws IOException {
        // WHAT IT PROVES: the file name is the user id, and only valid ids are listed.
        write("user-b", "skills: []");
        write("user-a", "skills: []");
        write("not valid", "skills: []");
        Files.writeString(dir.resolve("notes.txt"), "not a profile");

        assertThat(source().userIds()).containsExactly("user-a", "user-b");
    }

    @Test
    void listsNoUsersWhenTheFolderDoesNotExist() {
        assertThat(new FileSkillProfileSource(dir.resolve("missing")).userIds()).isEmpty();
    }

    @Test
    void readsTheOptionalListOfCountries() throws IOException {
        write("user-c", """
                skills:
                  - name: Java
                    weight: 5
                countries: [Denmark, " Sweden "]
                """);
        write("user-d", """
                skills:
                  - name: Java
                    weight: 5
                """);

        assertThat(source().profileFor("user-c").countries()).containsExactly("Denmark", "Sweden");
        // No list means every country.
        assertThat(source().profileFor("user-d").countries()).isEmpty();
    }

    @Test
    void refusesACountryListThatIsNotAListOfNames() throws IOException {
        write("user-e", "countries: Denmark\n");
        write("user-f", "countries: [Denmark, 5]\n");

        assertThatThrownBy(() -> source().profileFor("user-e")).isInstanceOf(InvalidProfileException.class);
        assertThatThrownBy(() -> source().profileFor("user-f")).isInstanceOf(InvalidProfileException.class);
    }
}
