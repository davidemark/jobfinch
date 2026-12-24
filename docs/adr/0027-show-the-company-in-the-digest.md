# 0027. Show the company name in the digest

Date: 2026-12-24
Status: accepted

## Context
The digest showed a title and a link, but not who publishes the job. With several sources the user
had to open each link to know the company. DavideMark asked for the name next to the title.

## What the feed has
We read the real feeds of five Teamtailor sites. Each posting (`item`) has a department
(`tt:department`, for example "Development"), a role and the locations, but **no company name**.
The name of the company is only in the title of the feed itself (`channel/title`): "XCI",
"Bankdata", "Lunar", "Twoday Sweden".

## Decision
- The parser reads the title of the channel as the company of every posting of that feed. A
  missing or empty title gives no company (null).
- The company is stored with the posting (migration V7), sent in the event "posting stored" and in
  the event "posting scored", and kept with the entry that waits for the digest.
- The digest shows "Title · Company" in the plain text and in the HTML. If there is no company, only
  the title is shown, never a dot with nothing after it.
- A feed has one company, so "several companies" cannot happen with this source.

## Alternatives
- The name from `sources.yml` (the source id, for example `xci`): it is in our own file, but it is a
  short code and not the written name of the company. It stays as the second choice for feeds with
  no title.
- The domain of the posting URL (`xci.teamtailor.com`): it is not the name, and some sites have their
  own domain (`jobs.flatpay.com`).
- The department: it says the team, not the company.

## Consequences
- The name is what the company writes in its career site, for example "Twoday Sweden".
- For a feed with a wrong or generic title the digest shows that title. A later change can add an
  optional name in `sources.yml` that wins over the title.
- Postings and entries stored before this change have no company: the digest shows only the title.
- The events got a new field (`company`). Old Kafka messages without it read as no company.
