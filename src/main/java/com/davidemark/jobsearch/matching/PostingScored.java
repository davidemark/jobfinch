package com.davidemark.jobsearch.matching;

/**
 * Published when a posting reaches a user's threshold. It is part of the public API of the
 * matching module (docs/adr/0014): the notification module reacts to it. It carries what the
 * digest needs and no email address. Its fields are a contract.
 */
public record PostingScored(
        String userId,
        Long postingId,
        String title,
        String url,
        int score,
        String explanation,
        String company) {
}
