# 0004. Use Teamtailor RSS feeds as the first source

Date: 2026-12-08
Status: accepted
Updated: 2026-12-18 (reasons added, the decision is unchanged)

## Context
The MVP needs one source that is public, structured and predictable.

## Decision
Read the RSS feed that Teamtailor career sites publish at /jobs.rss.

Why this source: one reader covers every company that uses Teamtailor, and the feed is
published to be read by other software, unlike HTML pages or job portals.

## Alternatives
- Other applicant tracking system APIs: structured, each with its own format.
  They can be added later.
- Job portals: wider coverage, terms of use to be checked one by one.
- Scraping HTML pages: works anywhere, breaks when the layout changes.

## Consequences
- One reader covers every company that uses Teamtailor.
- Each feed covers one company, so the list of companies is configuration.
- Descriptions are HTML and must be cleaned.
- Feeds return 100 jobs by default, so larger ones need paging.
- Each site's terms and robots rules must be checked, and checked again before the
  service is offered to other users.
