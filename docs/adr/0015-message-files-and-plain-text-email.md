# 0015. Email texts live in message files, one per language

Date: 2026-12-18
Status: accepted
Updated: 2026-12-18 (reasons added, the decision is unchanged)

## Context
The digest (0013) is written in English for now, but other languages must be easy to
add later, and each user can have their own language.

## Decision
Every word of the email is in `notification/messages.properties` (English, the default).
A language is added with a file `messages_<language>.properties` that holds the keys that
change; a missing key falls back to English. Spring's message mechanism picks the file from
the language in the user's profile (`notification.language`, default `en`). The language of
the computer running the application is ignored. The email is plain text for now; HTML can
be added later with its own record.

Why plain text: every mail program shows it and it is easy to test exactly; HTML can be
added later if it is needed.

## Alternatives
- Texts written in the code: the simplest, but each new language would be a code change.
- A template engine with one template per language: useful when HTML arrives, too heavy for
  a short plain text.
- A translation service or library: more than a handful of lines needs.

## Consequences
- A new language is a new file and no code change, and a partial translation still works.
- A translation is not checked at build time: a typo in a key shows up as English text.
- Plurals use the message format of Java, which is enough for English and simple languages;
  a language with complex plural rules may need more.
- The application reads the language from the profile, so a user can change it by
  editing the profile file.
