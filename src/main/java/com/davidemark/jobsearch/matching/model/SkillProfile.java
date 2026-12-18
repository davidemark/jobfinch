package com.davidemark.jobsearch.matching.model;

import java.util.List;

/**
 * What a user wants to find: skills that raise the score, terms that lower it, and the
 * score a posting needs to be reported (see docs/adr/0010 and 0011).
 *
 * @param email    address for the digest, optional here: the notification module uses it
 * @param language language of the email, as a language tag such as "en" (default "en")
 */
public record SkillProfile(
        String userId,
        String email,
        String language,
        List<Skill> skills,
        List<Skill> avoid,
        int threshold) {

    public SkillProfile {
        if (threshold < 1) {
            throw new IllegalArgumentException("threshold must be at least 1");
        }
        language = language == null || language.isBlank() ? "en" : language.trim();
        skills = skills == null ? List.of() : List.copyOf(skills);
        avoid = avoid == null ? List.of() : List.copyOf(avoid);
    }
}
