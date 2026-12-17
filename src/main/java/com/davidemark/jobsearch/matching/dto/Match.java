package com.davidemark.jobsearch.matching.dto;

/**
 * One reason for a score.
 *
 * @param term    the skill or avoided term that was found
 * @param points  what it added (negative for an avoided term)
 * @param inTitle true when it was found in the title
 */
public record Match(String term, int points, boolean inTitle) {
}
