# ADR-0008: Navigation library

- Status: Accepted
- Date: 2026-11-25

## Context

Need type-safe navigation with a bottom bar of 5 tabs, working on Android and iOS.

## Decision

Use JetBrains' Compose Multiplatform Navigation with `@Serializable` routes. At scaffold time, prefer Navigation 3 if its Compose Multiplatform artifact is stable; otherwise Navigation 2 type-safe API. Screens never depend on navigation types — Routes pass lambdas.

## Consequences

+ Official, maintained, KMP-ready.
− Final choice between Nav 2/Nav 3 made in Phase 0; update this ADR.
