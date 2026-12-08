# 0003. Use Maven and JUnit

Date: 2026-12-08
Status: accepted

## Context
The project needs a build tool and a test framework.

## Decision
Maven for the build, JUnit for the tests, Mockito for mocks.
Maven and JUnit are chosen mainly because they are already familiar.

## Alternatives
- Gradle: faster incremental builds and more flexible, but build scripts are code
  and can become hard to follow.
- TestNG: capable, but JUnit is what Spring Boot's test support includes by default.

## Consequences
- A conventional, declarative build that is easy to read.
- The configuration is verbose, and custom build steps are less convenient.
