package com.davidemark.jobsearch.matching.model;

import java.util.List;

/**
 * What a user wants to find: skills that raise the score, terms that lower it, and the
 * score a posting needs to be reported (see docs/adr/0010 and 0011).
 *
 * @param email    address for the digest, optional here: the notification module uses it
 * @param language language of the email, as a language tag such as "en" (default "en")
 * @param countries countries the user wants, as the feeds write them, for example "Denmark"; empty
 *                  means every country (docs/adr/0025)
 */
public record SkillProfile(
        String userId,
        String email,
        String language,
        List<Skill> skills,
        List<Skill> avoid,
        int threshold,
        List<String> countries) {

    public SkillProfile {
        if (threshold < 1) {
            throw new IllegalArgumentException("threshold must be at least 1");
        }
        language = language == null || language.isBlank() ? "en" : language.trim();
        skills = skills == null ? List.of() : List.copyOf(skills);
        avoid = avoid == null ? List.of() : List.copyOf(avoid);
        countries = countries == null ? List.of() : List.copyOf(countries);
    }

    /** A profile that accepts every country. */
    public SkillProfile(String userId, String email, String language, List<Skill> skills, List<Skill> avoid,
            int threshold) {
        this(userId, email, language, skills, avoid, threshold, List.of());
    }

    /**
     * Whether a posting is in the countries of this user (docs/adr/0025). It is accepted if the
     * user has no country list, if the feed says it is fully remote (from any country), if the feed
     * gave no country (unknown: better one posting too many than one lost), or if one of its
     * countries is in the list (names are compared ignoring case and spaces at the ends).
     */
    public boolean acceptsPlace(List<String> postingCountries, boolean remote) {
        if (countries.isEmpty() || remote || postingCountries == null || postingCountries.isEmpty()) {
            return true;
        }
        return postingCountries.stream().anyMatch(place -> countries.stream()
                .anyMatch(wanted -> wanted.trim().equalsIgnoreCase(place.trim())));
    }
}
