# ADR-0006: Testing stack

- Status: Accepted
- Date: 2026-11-25

## Context

Maintainability depends on fast, layered tests; reminders and data integrity need exhaustive tests; UI must not silently regress.

## Decision

kotlin.test + assertk + Turbine for unit/ViewModel tests; fakes in `core:testing`; SQLDelight JDBC driver for data tests; CMP `runComposeUiTest` for UI behaviour; Roborazzi for screenshots (themes × locales × font scale); Konsist for architecture rules; Maestro for cross-platform E2E; Kover for coverage.

## Consequences

+ Most tests run on the JVM in seconds.
+ Maestro flows work for both Android and iOS.
− iOS rendering not pixel-tested (shared Compose code; manual review).
