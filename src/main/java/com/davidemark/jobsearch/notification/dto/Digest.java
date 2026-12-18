package com.davidemark.jobsearch.notification.dto;

/** The text of one digest email, in plain text (docs/adr/0015). */
public record Digest(String subject, String body) {
}
