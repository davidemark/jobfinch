# 0003. Use Maven and JUnit

Date: 2026-12-08
Status: accepted
Updated: 2026-12-18 (reasons added, the decision is unchanged)

## Context
The project needs a build tool and a test framework.

## Decision
Maven for the build, JUnit for the tests, Mockito for mocks.
Maven and JUnit are chosen mainly because they are already familiar.

Why Mockito: it is already part of Spring Boot's test starter, so it adds no dependency.
It is used only to replace a part that is slow or outside the application; code that
uses the database is tested against a real PostgreSQL (see 0007).

## Alternatives
- Gradle: faster incremental builds and more flexible, but build scripts are code
  and can become hard to follow.
- TestNG: capable, but JUnit is what Spring Boot's test support includes by default.

## Consequences
- A conventional, declarative build that is easy to read.
- The configuration is verbose, and custom build steps are less convenient.
