# 0008. Use Flyway for schema migrations

Date: 2026-12-17
Status: accepted

## Context
The database schema changes as the application grows, and it must change the same
way on every machine and in every environment.

## Decision
Flyway, with plain SQL migrations in src/main/resources/db/migration.

## Alternatives
- Let Hibernate generate the schema: convenient, but leaves no history of the
  changes and can alter or drop data.
- Liquibase: the same job, with XML or YAML changelogs that are harder to read
  than SQL.

## Consequences
- The history of the schema is in the repository.
- A migration that has been applied must never be edited: a new one is added.
- Schema changes are written as SQL by hand.
