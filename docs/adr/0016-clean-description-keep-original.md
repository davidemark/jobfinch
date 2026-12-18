# 0016. Clean the description to plain text, keep the original

Date: 2026-12-18
Status: accepted

## Context
The feed sends the description as HTML. Scoring (0011) reads the whole text, so tags,
attributes and entities cause false matches (a skill in a link or a class name) and
missed ones (`C&#43;&#43;`, `Spring&nbsp;Boot`). Other uses, such as an excerpt in the
email, also want readable text.

## Decision
1. On import the description is converted to plain text with jsoup: tags removed, entities
   decoded, script and style dropped, paragraphs, list items and line breaks kept as line
   breaks, whitespace collapsed.
   Why jsoup: real HTML has unclosed and badly nested tags and odd entities; jsoup reads it
   the way browsers do and does not break, while the JDK and Spring have no suitable HTML
   parser.
2. Both versions are stored: `description` (the original HTML) and `description_text`.
   Why keep the original: the feed only lists open postings, so a closed posting cannot be
   downloaded again and the original exists only in our database. A column can be dropped
   at any time, lost data cannot be recovered. The cleaning will have flaws, and with the
   original it can be improved and applied again to old postings.
3. Scoring and the PostingStored event use the text; the original is only for redoing the
   cleaning. Why this rule: two fields for one thing can be confused, so which one to use
   is written down.

## Alternatives
- Strip tags with regular expressions: breaks on invalid HTML and misses entities, which
  are exactly the cases that cause the problem.
- Store only the clean text: simpler, but the cleaning would be final and the original
  could not be recovered.
- Clean at scoring time only: repeats the work on every scoring, and every other use would
  have to clean again.

## Consequences
- A new dependency, jsoup, a widely used and maintained HTML parser.
- Descriptions take about twice the space, which is small next to the rest of the data.
- Links inside the text are lost; the link of the posting is a separate field.
- Rows imported before this step have no clean text. No real data exists yet, so no
  backfill is written; with real data, one would be needed.
- Plain text is also a cleaner input for other tools, including language models, but
  no such use is decided here.
