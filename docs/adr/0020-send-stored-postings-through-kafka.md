# 0020. Send the "posting stored" event through Kafka

Date: 2026-12-19
Status: accepted
Updated: 2026-12-19 (retries and a dead-letter topic, found while testing)

## Context
Decision 0001 said to add Kafka after the MVP, and 0012 said an event can be published to
Kafka later. The MVP works, so this is the step.

The honest starting point: this application does not need Kafka. It is one process, and it
handles a few dozen postings a day. The in-process events of 0012 are enough for that.
Kafka is added for two reasons:
- A real benefit: a new consumer (a second way to notify, a language model) can read the
  events without any change to the code that produces them, and old events can be read again
  from the log.
- A goal of the project: to learn and show Kafka in a working system, as a clear step and not
  as decoration.

## Decision
1. One hop goes through Kafka: `PostingStored` (ingestion to matching). The other hop
   (`PostingScored`, matching to notification) stays an in-process event.
   Why: one hop is enough to show the pattern and its costs, and it limits the risk.
   Moving every hop would add work without teaching more.
2. The producer side uses Spring Modulith event externalization (`spring-modulith-events-kafka`).
   The event is first saved in the event publication table, in the same transaction as the
   posting, and then sent to Kafka.
   Why: if Kafka is down or the application stops, no event is lost, because it stays in the
   table and is sent again later. It is the "outbox" pattern, and we already have the table
   (0006, 0012).
3. The consumer in matching is a `@KafkaListener` on the topic `postings.stored`, in its own
   consumer group.
   Why: it is the normal Spring way, and a new consumer with another group gets every event too.
4. The message key is the posting id, and the value is JSON.
   Why: the same posting always goes to the same partition, so its events stay in order. JSON
   is easy to read and to debug, and it is enough at this size.
5. Kafka runs in KRaft mode (no ZooKeeper), one node, image `apache/kafka`, in `compose.yaml`.
   Tests use Testcontainers with the same image.
   Why: KRaft is the current way, and one node is enough for development and tests.
6. The consumer must be idempotent, because Kafka delivers at least once.
   Why: after a failure the same message can arrive twice. Scoring a posting twice must not
   send two digest lines; the pending queue already ignores a duplicate (0014).

## Alternatives
- Keep in-process events only: simpler, with one less service to run, and it fully meets the
  needs of today. It is the right choice if learning Kafka is not a goal.
- Move every hop to Kafka: it looks more consistent, but it adds failure cases to every
  hop and teaches nothing new.
- Write directly with `KafkaTemplate`, without the outbox: less to learn, but an event can be
  lost between the database and Kafka.
- Another broker (RabbitMQ, Redis Streams): simpler to run, but they do not keep a log that
  can be read again, and Redis is planned for another job (0001).

## Consequences
- One more service must run (about 0.5 to 1 GB of memory). The application needs it to
  start, so `compose.yaml` and the tests get a Kafka container.
- Delivery is at least once and the order is kept only for one posting id. The consumer is
  written for that.
- The event becomes a public contract: its JSON fields cannot change without care.
  Ingestion and matching must agree on them.
- The module boundary is still checked by Spring Modulith, and the event class stays the
  same.
- Spring Modulith saves the event first and sends it to Kafka after the commit, in the default
  "module listener" mode. The event stays in the publication table until Kafka accepts it. The
  "outbox" mode of Modulith needs two other libraries and is not used.
- A message that fails is tried again five times, one second apart, and then copied to the
  dead-letter topic `postings.stored.DLT`. A message that cannot be read as a posting goes there
  at once. Why: the default is one try and then skip, which would lose postings during a short
  problem such as a database restart. The dead-letter topic keeps them, and one bad message
  does not block the others.
- A failure test is needed: with Kafka stopped, a stored posting must still arrive later.
- Secrets and personal data are not sent: the event has the posting text and its link only.

See also 0023: the application can run without Kafka on a small computer.
See also 0024: unfinished events are sent again, stuck ones and dead letters are reported, and the test with a stopped Kafka exists.
