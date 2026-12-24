# 0023. Make Kafka optional for small computers

Date: 2026-12-24
Status: accepted

## Context
Kafka carries one event, "posting stored", from ingestion to matching (0020). It was measured on
a small, old computer (2 cores, 3.6 GB of RAM), with the whole application running for a full
round (start, download, scoring, digest):

| | With Kafka | Without Kafka |
|---|---|---|
| RAM at rest | about 1090 MB | about 465 MB (measured, peak 470 MB) |
| CPU at rest | about 75% of one core (Kafka alone about 70%) | about 2% of one core |
| Container images | 1.24 GB | 0.78 GB |
| Start, until the application is ready | about 2 minutes | about 40 seconds |

Both columns were measured with the real feed on the same computer. Without Kafka, one full
round also worked: 10 postings downloaded, scored, one digest with 2 postings, and no event left
unfinished. A smaller heap for Kafka saved only about 12 MB, because most of its memory is not heap. The
application itself does not need Kafka (0020). For one person at home, on a computer that runs
other services too, the cost of a broker is large compared with its use.

## Decision
Kafka stays the normal way, in production, development and tests. The application can also run
without it, with the Spring profile `no-kafka`:
- The event "posting stored" is then handled inside the application. Spring Modulith saves it in
  the database before the listener runs and marks it finished when the listener ends. An event
  that did not finish, for example after a stop, is sent again at the next start.
- The Kafka part of Spring Boot is switched off, so nothing tries to reach a broker.
- The scoring work is one class used by both ways to receive the event, so the result is the
  same.
- In `compose.yaml` the service `app-no-kafka` starts the application with this profile and needs
  only PostgreSQL. Starting only the services named in the command keeps Kafka down.

Why: the design already isolates Kafka behind one event (0012, 0020), so the cost of a second way
to receive it is small, and it lets the same code run on a big or a small computer. It is also a
real use of a modular design: a part can be switched on or off by configuration.

## Alternatives
- Remove Kafka: simplest, but it loses the reason for 0020 (events that can be read again, new
  readers, a skill worth showing).
- Always run Kafka: simple, but the application would not fit well on a small home server.
- A lighter broker (for example Redpanda or a smaller Kafka setup): not measured. It would still
  be one more service to run, with its own memory, and it would not remove the question.

## Consequences
- Two ways to receive the event must both be kept working. A test runs the whole path with the
  profile (`NoKafkaPipelineTests`), and it also runs in the build on GitHub.
- Without Kafka there is no dead-letter topic. A scoring that fails stays unfinished in the
  event table, and it is tried again at the next start. Someone should look at unfinished events
  (the table `event_publication`, rows without a completion date), just as someone should look at
  the dead-letter topic with Kafka. Neither is watched yet.
- Without Kafka the new readers and the replay of old events (the reasons for 0020) are not
  available. They need Kafka.
- With Kafka, an event that was not sent to the broker before a stop is not sent again at the
  start (Spring Modulith's default). This is not changed here. It is a known gap, listed with
  the missing test for a stopped Kafka.
