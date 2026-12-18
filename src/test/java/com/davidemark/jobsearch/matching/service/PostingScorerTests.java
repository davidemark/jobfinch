package com.davidemark.jobsearch.matching.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.davidemark.jobsearch.matching.dto.ScoreResult;
import com.davidemark.jobsearch.matching.model.Skill;
import com.davidemark.jobsearch.matching.model.SkillProfile;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Plain unit tests of the scoring rules in docs/adr/0011. The scorer has no
 * dependencies, so there is nothing to mock: each test gives a profile and a text
 * and checks the score and the reasons.
 */
class PostingScorerTests {

    private final PostingScorer scorer = new PostingScorer();

    private static SkillProfile profile(List<Skill> skills, List<Skill> avoid, int threshold) {
        return new SkillProfile("user-a", null, null, skills, avoid, threshold);
    }

    private static Skill skill(String name, int weight, String... aliases) {
        return new Skill(name, weight, List.of(aliases));
    }

    @Test
    void addsTheWeightOfEachSkillFoundInTheDescription() {
        // WHAT IT PROVES: the basic rule, a sum of weights.
        SkillProfile p = profile(List.of(skill("Java", 5), skill("Kafka", 3), skill("Rust", 2)), List.of(), 1);

        ScoreResult result = scorer.score(p, "Developer", "We use Java and Kafka every day.");

        assertThat(result.score()).isEqualTo(8);
    }

    @Test
    void aSkillInTheTitleCountsDouble() {
        // WHAT IT PROVES: the title is a stronger signal than the description.
        SkillProfile p = profile(List.of(skill("Java", 5)), List.of(), 1);

        ScoreResult result = scorer.score(p, "Java Developer", "Join us.");

        assertThat(result.score()).isEqualTo(10);
        assertThat(result.matches().get(0).inTitle()).isTrue();
    }

    @Test
    void aSkillCountsOnceEvenIfItAppearsManyTimes() {
        // WHY: otherwise a long text would always beat a short, precise one.
        SkillProfile p = profile(List.of(skill("Java", 5)), List.of(), 1);

        ScoreResult result = scorer.score(p, "Java Developer", "Java, Java and more Java.");

        assertThat(result.score()).isEqualTo(10);
        assertThat(result.matches()).hasSize(1);
    }

    @Test
    void matchesWholeWordsOnly() {
        // WHAT IT PROVES: "Java" is not found inside "JavaScript".
        SkillProfile p = profile(List.of(skill("Java", 5)), List.of(), 1);

        ScoreResult result = scorer.score(p, "Frontend Developer", "We write JavaScript and TypeScript.");

        assertThat(result.score()).isZero();
    }

    @Test
    void ignoresCase() {
        SkillProfile p = profile(List.of(skill("Spring Boot", 4)), List.of(), 1);

        assertThat(scorer.score(p, "dev", "experience with SPRING BOOT").score()).isEqualTo(4);
    }

    @Test
    void findsASkillThroughItsAliases() {
        // WHAT IT PROVES: only the words written in the profile are searched, so aliases
        // are how a user covers other spellings or other languages.
        SkillProfile p = profile(List.of(skill("PostgreSQL", 3, "postgres")), List.of(), 1);

        assertThat(scorer.score(p, "dev", "We run Postgres in production").score()).isEqualTo(3);
    }

    @Test
    void worksWithTermsMadeOfSymbols() {
        // WHY: "whole word" is checked with letters and digits, not with \b, which
        // would fail on terms like C#, C++ or .NET.
        SkillProfile p = profile(List.of(skill("C#", 3), skill(".NET", 3), skill("C++", 2)), List.of(), 1);

        ScoreResult result = scorer.score(p, "dev", "We need C#, .NET and C++ skills.");

        assertThat(result.score()).isEqualTo(8);
    }

    @Test
    void findsASkillInsideHtml() {
        // WHAT IT PROVES: descriptions are still HTML at this stage (see docs/adr/0004).
        SkillProfile p = profile(List.of(skill("Java", 5)), List.of(), 1);

        assertThat(scorer.score(p, "dev", "<ul><li>Java</li></ul>").score()).isEqualTo(5);
    }

    @Test
    void anAvoidedTermLowersTheScoreOnce() {
        SkillProfile p = profile(List.of(skill("Java", 5)), List.of(skill("PHP", 4)), 1);

        ScoreResult result = scorer.score(p, "dev", "Java, PHP and more PHP.");

        assertThat(result.score()).isEqualTo(1);
    }

    @Test
    void reportsOnlyWhatReachesTheThreshold() {
        SkillProfile p = profile(List.of(skill("Java", 5)), List.of(), 8);

        assertThat(scorer.score(p, "dev", "Java").meetsThreshold()).isFalse();
        assertThat(scorer.score(p, "Java dev", "").meetsThreshold()).isTrue();
    }

    @Test
    void explainsTheScore() {
        // WHY: the user must see why a posting was chosen to tune the weights.
        SkillProfile p = profile(List.of(skill("Java", 5), skill("Kafka", 3)), List.of(skill("PHP", 4)), 1);

        ScoreResult result = scorer.score(p, "Java Developer", "Kafka and PHP");

        assertThat(result.explanation()).isEqualTo("Java +10 (title), Kafka +3, PHP -4");
    }

    @Test
    void copesWithAMissingDescription() {
        SkillProfile p = profile(List.of(skill("Java", 5)), List.of(), 1);

        assertThat(scorer.score(p, "Java dev", null).score()).isEqualTo(10);
    }
}
