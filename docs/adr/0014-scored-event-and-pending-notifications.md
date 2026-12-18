# 0014. Notification learns of scores through an event

Date: 2026-12-18
Status: accepted

## Context
The notification module must send the postings that reached a user's threshold, but
the scores belong to the matching module (see 0002 and 0012).

## Decision
Matching publishes a PostingScored event when a score reaches the threshold. It carries
the user id, the posting title and link, the score and the reasons. Notification
handles it and stores a pending entry in its own table, with a unique key on user and
posting. The email address is not in the event or in the table: when it sends, the
notification module asks a small public interface of matching.

## Alternatives
- Notification reads matching's scores table: simpler, but it breaks the module
  boundary.
- Notification asks ingestion and matching for data at send time: more calls, and
  the digest depends on other modules being available.

## Consequences
- The digest is built from notification's own data.
- The event is a contract, and PostingStored needs to carry the posting link too.
- The address stays where the profile is, and is not copied into stored events.
- Delivering an event twice must not create two pending entries.
