# 0005. Organize packages by module

Date: 2026-12-08
Status: accepted

## Context
The application is a modular monolith (see 0002). The package layout decides
whether the module boundaries are visible.

## Decision
One package per module, with layers inside it (controller, service, repository,
model, dto). A module has only the layers it needs.

## Alternatives
- One package per layer for the whole application: familiar, but any class can use
  any other and the modules disappear.
- One flat package per module with package-private classes: boundaries enforced by
  the compiler, but all layers are mixed together.

## Consequences
- The code of a feature is in one place.
- Classes in sub-packages must be public for Java, so the boundaries need a test
  to be enforced (see 0006).
