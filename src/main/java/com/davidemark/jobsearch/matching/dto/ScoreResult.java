package com.davidemark.jobsearch.matching.dto;

import java.util.List;
import java.util.stream.Collectors;

/** The score of a posting for a user, with the reasons and whether it reaches the threshold. */
public record ScoreResult(int score, boolean meetsThreshold, List<Match> matches) {

    public ScoreResult {
        matches = List.copyOf(matches);
    }

    /** For example: "Java +10 (title), Kafka +3, PHP -4". */
    public String explanation() {
        return matches.stream()
                .map(m -> "%s %+d%s".formatted(m.term(), m.points(), m.inTitle() ? " (title)" : ""))
                .collect(Collectors.joining(", "));
    }
}
