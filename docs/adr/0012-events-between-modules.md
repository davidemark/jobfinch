# 0012. Connect modules with Spring Modulith events

Date: 2026-12-17
Status: accepted

## Context
When ingestion stores a new posting, matching must score it for each user.
Ingestion must not depend on matching (see 0002), and a failure in scoring must
not undo the storing of the posting.

## Decision
Ingestion publishes a PostingStored event. Matching handles it with
@ApplicationModuleListener: after the posting is committed, asynchronously, with
the event kept in the database until it is handled. The event carries the id,
title and description, so matching never reads ingestion's data.

## Alternatives
- Direct call from ingestion to matching: simple, but it couples the modules.
- Synchronous event in the same transaction: a scoring failure would roll back
  the posting.
- Kafka from the start: not needed yet (see 0001). The event can be published to
  Kafka later.

## Consequences
- A failing handler does not lose the event: it stays unhandled and can be retried.
- An event can be delivered more than once, so scoring must be idempotent
  (a unique key on posting and user).
- Handling is asynchronous: tests wait for the result.
- One more table, and a policy to clean handled events when they grow.
- The event is part of ingestion's public API, and its fields are a contract.
