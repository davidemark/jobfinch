# 0002. Build a modular monolith

Date: 2026-12-08
Status: accepted

## Context
The application has distinct steps (fetch, match, notify) that should be able to
change independently. The expected load is small.

## Decision
One deployable application, split into modules with explicit boundaries.
Modules communicate through events.

## Alternatives
- Microservices: independent deployment and scaling, at the cost of more
  infrastructure, network failures to handle and harder testing.
- A monolith without module boundaries: faster at first, harder to change later.

## Consequences
- Simple to run, test and debug.
- Boundaries are not enforced by the network, so they need to be checked by tests.
- All modules are deployed and scaled together.
- A module can be extracted later if there is a real need.
