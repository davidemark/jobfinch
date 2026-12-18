# 0007. Use PostgreSQL

Date: 2026-12-06
Status: accepted
Updated: 2026-12-18 (reasons added, the decision is unchanged)

## Context
The data is relational: users, postings and scores that refer to each other, with
rules such as "the same posting is stored once".

## Decision
PostgreSQL as the database.

Why PostgreSQL: it enforces constraints and types strictly by default, and this data
relies on them (one row per posting, one score per posting and user). It also supports
INSERT ... ON CONFLICT, which makes handling an event twice safe (see 0012).

## Alternatives
- MySQL or MariaDB: comparable for this use, less strict by default.
- H2 or another in-memory database: fast for tests, but it behaves differently
  from the real one, so tests could pass where production fails.
- A document database such as MongoDB: fits loosely structured data, not data
  with relations and constraints.

## Consequences
- Constraints (for example a unique key on the posting id) protect the data.
- Tests run against a real PostgreSQL started by Testcontainers.
- The application needs a database container to run.
