# 0026. The digest email is HTML, with the logo inside the message

Date: 2026-12-24
Status: accepted

## Context
The digest was plain text. DavideMark wanted the email to look like his project, with the JobFinch
logo (a pixel-art canary, `assets/`). A plain text email cannot show a picture.

## Decision
- The email has two parts, plain text and HTML (type `multipart/alternative`). A mail program that
  cannot show HTML, or a user who chose plain text, still gets the same content.
- The logo is attached to the message and shown with `cid:jobfinch-logo` ("inline image"). It is
  not loaded from a web address: many mail programs block pictures from the web, and the
  application has no public address.
- The logo for the email is a small copy (176 x 160 pixels, shown at half size) in
  `src/main/resources/notification/`. The large one stays in `assets/`.
- Everything that comes from a feed (title, reasons) is escaped, and only `http://` and `https://`
  links become clickable. A feed must not be able to put a script or a `javascript:` link in an email.
- The texts are in the message files (record 0015), so a new language works for HTML too.
- The sender is now `JavaMailSender` (it sends a MIME message) and not `MailSender`.

## Alternatives
- A logo loaded from a web address: needs a public site and is often blocked by the mail program.
- A template engine (Thymeleaf): good for a big email, but a new dependency for one small page.
  The HTML is short and built in one method. This can change if the email grows.
- Keep plain text only: simplest, but no picture.

## Consequences
- The email is a little bigger (the logo is about 1 KB).
- The plain text and the HTML must say the same. A test checks postings, order and links in both.
- The look was tested only in Mailpit. Gmail and other programs can show small differences.
