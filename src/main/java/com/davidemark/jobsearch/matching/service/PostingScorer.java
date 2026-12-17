package com.davidemark.jobsearch.matching.service;

import com.davidemark.jobsearch.matching.dto.Match;
import com.davidemark.jobsearch.matching.dto.ScoreResult;
import com.davidemark.jobsearch.matching.model.Skill;
import com.davidemark.jobsearch.matching.model.SkillProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Scores a posting against a profile with weighted keywords (see docs/adr/0011).
 *
 * A skill counts once. Found in the title it adds twice its weight, found only in the
 * description it adds its weight. An avoided term subtracts its weight, once. Words are
 * matched whole and without regard to case, so "Java" is not found in "JavaScript".
 */
@Component
public class PostingScorer {

    public ScoreResult score(SkillProfile profile, String title, String description) {
        List<Match> matches = new ArrayList<>();
        int total = 0;

        for (Skill skill : profile.skills()) {
            if (contains(title, skill)) {
                matches.add(new Match(skill.name(), skill.weight() * 2, true));
                total += skill.weight() * 2;
            } else if (contains(description, skill)) {
                matches.add(new Match(skill.name(), skill.weight(), false));
                total += skill.weight();
            }
        }
        for (Skill avoided : profile.avoid()) {
            boolean inTitle = contains(title, avoided);
            if (inTitle || contains(description, avoided)) {
                matches.add(new Match(avoided.name(), -avoided.weight(), inTitle));
                total -= avoided.weight();
            }
        }
        return new ScoreResult(total, total >= profile.threshold(), matches);
    }

    private static boolean contains(String text, Skill skill) {
        if (text == null || text.isBlank()) {
            return false;
        }
        for (String term : skill.terms()) {
            if (wholeWord(term).matcher(text).find()) {
                return true;
            }
        }
        return false;
    }

    /** The term, not preceded or followed by a letter or digit, so "C#" and ".NET" work too. */
    private static Pattern wholeWord(String term) {
        return Pattern.compile("(?<![\\p{L}\\p{N}_])" + Pattern.quote(term) + "(?![\\p{L}\\p{N}_])",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }
}
