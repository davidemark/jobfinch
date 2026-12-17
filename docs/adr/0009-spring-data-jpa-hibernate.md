# 0009. Use Spring Data JPA with Hibernate

Date: 2026-12-17
Status: accepted

## Context
The application reads and writes postings, users and scores in PostgreSQL.

## Decision
Spring Data JPA with Hibernate. Hibernate only validates the schema
(ddl-auto=validate): Flyway owns it.

## Alternatives
- JdbcTemplate or Spring Data JDBC: closer to SQL and simpler to reason about,
  with less mapping support.
- jOOQ: type-safe SQL written in Java, a larger tool to learn and license.

## Consequences
- Less repetitive data access code.
- The SQL is generated, so queries must be checked (logs, tests) to avoid
  surprises such as N+1 queries.
- If entities and migrations disagree, the application does not start.
