# 0009. Use Spring Data JPA with Hibernate

Date: 2026-12-17
Status: accepted
Updated: 2026-12-18 (reasons added, the decision is unchanged)

## Context
The application reads and writes postings, users and scores in PostgreSQL.

## Decision
Spring Data JPA with Hibernate. Hibernate only validates the schema
(ddl-auto=validate): Flyway owns it.

Why JPA with Hibernate:
- Most data access here is plain saving and finding, which Spring Data generates, so
  there is less repetitive code than with JDBC.
- It is the most widely used choice in Spring projects, so the code is familiar to
  readers and to the author. The project is also a showcase, which counts.
- Where the database must decide (insert if absent, see 0012), the query is written by
  hand: Hibernate is not asked to do what it does badly.
Why not the others: plain JDBC is too verbose; JdbcTemplate and Spring Data JDBC are a
real alternative, with less automatic behavior, but they are less used.

## Alternatives
- JdbcTemplate or Spring Data JDBC: closer to SQL and simpler to reason about,
  with less mapping support.
- jOOQ: type-safe SQL written in Java, a larger tool to learn and license.

## Consequences
- Less repetitive data access code.
- The SQL is generated, so queries must be checked (logs, tests) to avoid
  surprises such as N+1 queries.
- If entities and migrations disagree, the application does not start.
- Some queries stay hand-written, and a native write needs a transaction opened by the
  caller.
