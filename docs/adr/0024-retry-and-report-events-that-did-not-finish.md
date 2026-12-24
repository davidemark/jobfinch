# 0024. Retry and report events that did not finish

Date: 2026-12-24
Status: accepted

## Context
The event "posting stored" can fail to finish in three ways:
- Kafka is down when the event is sent. The posting is stored, but the event stays unfinished in
  the table `event_publication`. Spring Modulith sends such an event again only when the
  application starts, so a posting could wait for days.
- A message cannot be handled and, after five tries, goes to the dead-letter topic (0020).
  Nobody read that topic, so the posting was lost without a word.
- Without Kafka (0023), a scoring that fails stays unfinished in the same table.

Records 0020 and 0023 both listed this as an open point, and 0020 promised a test with a stopped
Kafka.

## Decision
- A scheduled job (`StuckEventsRetry`) runs every 5 minutes. It sends again every event that is
  unfinished and older than 2 minutes. This works with Kafka and without it. It is safe because
  the readers are idempotent (0020): the same posting scored twice gives one score.
- The same job writes one ERROR to the log, with the count, the age of the oldest event and the
  listeners, when an event is still unfinished after 30 minutes.
- With Kafka, a small reader (`DeadLetterWatcher`) writes an ERROR for every message in the
  dead-letter topic, with its key and the reason. It only reports: it does not try again, because
  the error handler already did.
- The times can be changed in `application.yaml` (`jobsearch.events`), and the interval with
  `EVENTS_RETRY_INTERVAL`.

Why: it closes the gap with very little code, and no new dependency. The log is the one place
the owner already looks, and the ERROR level is easy to find or to forward later.

## Alternatives
- Spring Boot Actuator and metrics: the usual way to watch a running system, but a new dependency
  and a monitoring tool to run. Too much for one person at home today. A good step if the
  application grows.
- An email when something is stuck: useful, but it needs a real mail server first (0013), and a
  stuck system may also be unable to send mail. The log comes first.
- Turn on the Modulith setting that sends unfinished events again at start: it covers a restart
  only, not a long run. The job covers both, so the setting is not needed with Kafka. It stays on
  for the profile `no-kafka` (0023).

## Consequences
- An event may be sent twice (once by the original attempt that was slow, once by the job). This
  is already safe.
- The retry job assumes one running copy of the application. With two copies both would send the
  same events again: harmless but wasteful, like the other scheduled jobs (0021).
- Reporting is only a log line. Someone has to read the log, or later forward it to an alert.
- Tests: `StuckEventsTests` (an old unfinished event is reported, a recent one is not, and
  postings stored while Kafka is frozen are scored after Kafka returns), and
  `DeadLetterWatcherTests`. The Kafka test freezes the shared container for about 12 seconds.
