# 0017. Download the feeds on a schedule, from a private list

Date: 2026-12-18
Status: accepted

## Context
Until now the reader only knew a sample file. To use real postings the application must
download the feeds of chosen companies, again and again, without bothering their sites
and without one broken site stopping the others.

## Decision
1. The companies to read are listed in a YAML file outside version control (`sources.yml`,
   path set by SOURCES_FILE). Each entry has a name and the address of the feed (https only).
   Why outside the repository: the list shows where a person wants to work, like the
   profiles (0010), and the repository may become public. Only an example is committed.
2. A scheduled job downloads the sources one after the other, by default at 01:00, 07:00,
   13:00 and 19:00 (configurable) and gives each feed to the importer.
   Why four times a day: postings change slowly, so a more frequent download would only
   load the sites of other people. Why those hours: the download of 07:00 ends before the
   digest of 08:00 (0013).
3. The download uses the HTTP client of the JDK, with a time limit to connect and to
   answer, a maximum size, a plain name in the User-Agent (project name and version, no
   personal data) and only https addresses.
   Why: a slow or huge answer must not block the application; the JDK client is enough for
   one request, so no new dependency.
4. Any problem with one source (network, a status other than 200, too big, not XML) is
   written in the log with the name of the source, and the job goes on with the next one.
   There is no retry inside a run: the next run is the retry.
   Why: simple, and it does not repeat requests to a site that is having problems.
5. The job writes a warning when a feed has no postings, and when it has exactly 100.
   Why: a feed that is empty or no longer used is easy to miss (several of the sites
   checked while choosing the first sources were empty), and Teamtailor feeds stop at 100
   postings, so some may be missing (0004).

## Alternatives
- Ask the site "has anything changed?" with ETag, and download only if it has: kinder to
  the sites, but it needs a table for the state of each source. Feeds here are small and
  duplicates are already ignored (0012), so it is left for later.
- Read robots.txt in the code: the person who adds a source checks the site once (0004),
  and the job feed paths are open on Teamtailor sites.
- A REST client library (RestClient, WebClient): a new dependency for one GET request.
- The list of sources in the database, with an API: needed with many users, but it adds
  accounts and migrations before they are needed (same reason as 0010).
- Search the web or ask a job aggregator for postings from many companies: wider, but it
  needs an account and a key, and its terms must be read. It can be added later as one more
  source (0004).

## Consequences
- The list is simple to edit by hand and stays out of the repository, and it is not backed
  up by the application. It must be kept up to date by hand: a company that closes its feed
  is only noticed through the warning of point 5.
- The name of a source is part of the identity of its postings (0004): renaming a source
  would store its postings again, so the name must not change.
- No terms of use were found on the first site (only a privacy policy for applicants); the
  terms of each new source must be read before it is added.
- Teamtailor tells robots that its content must not be used to train AI models (it may be
  given to a model as input). The radar only matches words, but this must be remembered if
  a language model is added.
- A feed with more than 100 postings is read only in part until paging is added.
- With two running instances each would download; the application assumes one (0013).
