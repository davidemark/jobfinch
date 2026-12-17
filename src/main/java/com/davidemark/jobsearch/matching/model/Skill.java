package com.davidemark.jobsearch.matching.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A skill (or a term to avoid) with the weight it has for a user.
 *
 * @param name    the main word searched in a posting
 * @param weight  from 1 (minor) to 5 (essential)
 * @param aliases other words for the same thing
 */
public record Skill(String name, int weight, List<String> aliases) {

    public Skill {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("a skill needs a name");
        }
        if (weight < 1 || weight > 5) {
            throw new IllegalArgumentException("weight of '" + name + "' must be from 1 to 5");
        }
        aliases = aliases == null ? List.of() : List.copyOf(aliases);
    }

    /** The name and its aliases: every word that counts as this skill. */
    public List<String> terms() {
        List<String> terms = new ArrayList<>();
        terms.add(name);
        terms.addAll(aliases);
        return terms;
    }
}
