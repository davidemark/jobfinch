# 0025. Filter postings by country

Date: 2026-12-24
Status: accepted

## Context
The radar read every posting of the feeds in `sources.yml` and scored it by words only. A feed can
hold postings from several countries: the first real feed has jobs in Denmark and one in
Singapore. A user who wants to work in a few countries should not be told about the others.

The Teamtailor feed already carries what is needed: each posting has one or more locations with a
country, written as an English name ("Denmark"), and a `remoteStatus`. Real feeds showed the values
`none`, `onsite` and `hybrid`. The value for a fully remote job is `fully` in the Teamtailor
documentation as far as we know, but it was not seen in a real feed yet.

## Decision
- The parser reads the countries of all locations of a posting (without repeats) and whether it is
  fully remote. Both are stored with the posting (migration V6) and carried in the event "posting
  stored" (two new fields, `countries` and `remote`; old messages without them still read, as "no
  country, not remote").
- A profile has an optional list `countries`. Without it every country is accepted.
- A posting is scored for a user if one of these is true: the user has no list; the feed says the
  job is fully remote (from any country); the feed gave no country; or one of its countries is in
  the list (names compared ignoring case and spaces at the ends).
- A posting that fails the rule is not scored for that user: no row is stored. This is also the
  first step against the growth of the scores table (record 0021).
- The rule is in the matching module. Ingestion only reports what the feed says.

Why: it is the smallest change that answers the need. The choices of DavideMark (2026-12-24):
Denmark, Sweden, Norway, Finland and Italy; any way of working (on site, hybrid, remote); and fully
remote jobs of other countries are wanted. Because "any way of working" is accepted, `hybrid` and
`onsite` do not filter anything: only the country does.

## Alternatives
- One list of countries for the whole application: simpler, but two users with different wishes
  would not be possible. The profile is already per user (0010).
- Keep the score row and only mark it as "outside the countries": the user could see it, but the
  table grows with rows nobody reads.
- Read the country from the text of the posting: fragile and wrong too often. The feed gives it.
- Use country codes (ISO) in the profile: cleaner, but the feed writes names, and a mapping is more
  code for little gain today. It may be needed for other sources.

## Consequences
- A posting with no country is kept, which can show a posting that is not in the wanted countries.
  This is on purpose: one too many is better than one lost.
- A job that is remote in practice but marked `none` or `onsite` in the feed is judged by its
  country. A job marked `hybrid` is judged by its country too.
- If "fully" is not the real value of Teamtailor, remote jobs of other countries will not be found
  until the parser is fixed. The test uses `fully`. Check a real feed when one appears.
- Names must match the feed: a feed in another language would write "Danmark". Only Teamtailor,
  which writes English names, is read today.
- The real profile of DavideMark needs the new line; he edits it himself (profiles are personal data).
- Postings stored before this change have an empty list and are treated as "country unknown".
