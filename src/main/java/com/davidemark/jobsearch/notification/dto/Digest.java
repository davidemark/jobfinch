package com.davidemark.jobsearch.notification.dto;

/**
 * One digest email: the subject, the same content as plain text and as HTML (docs/adr/0015 and
 * 0026). Mail programs that cannot show HTML use the plain text.
 */
public record Digest(String subject, String body, String html) {
}
