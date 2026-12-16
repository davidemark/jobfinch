# 0006. Use Spring Modulith to check module boundaries

Date: 2026-12-16
Status: accepted

## Context
Java does not prevent a module from using the internals of another (see 0005).
Without a check, the modular monolith (0002) would erode as the code grows.

## Decision
Use Spring Modulith. A test fails when a module depends on the internals of
another, and modules communicate through application events.

## Alternatives
- ArchUnit: older and more widely known, rules are written by hand, no event
  support.
- No automated check: relies on discipline, which does not scale.

## Consequences
- Boundary violations are caught by the build.
- Events can later be published to Kafka, being stored first so none is lost.
- One more dependency, less widespread than JUnit or Spring Core.
- Compatibility with the Spring Boot version is checked at the scaffold. If it
  fails, ArchUnit replaces it and this record is marked as superseded.
