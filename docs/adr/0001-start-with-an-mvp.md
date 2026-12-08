# 0001. Start with an MVP, add Kafka and Redis later

Date: 2026-12-08
Status: accepted

## Context
The project is meant to be modular and to use Kafka and Redis. It is built by one
developer in spare time, who must understand and be able to explain all the code.

## Decision
Build a working Java MVP first, without Kafka and Redis. Add them one at a time.

## Alternatives
Build the full stack from the start.

## Consequences
- Something usable exists earlier and is easier to understand.
- Each tool is added to solve a problem that can be shown.
- Module boundaries must be clean from the start, or adding Kafka means rewriting.
- Some code written for the MVP will be changed later.
