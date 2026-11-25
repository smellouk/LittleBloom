# ADR-0001: Kotlin Multiplatform + Compose Multiplatform

- Status: Accepted
- Date: 2026-11-25

## Context

Need Android and iOS from one small codebase maintained by one person, with native access to alarms, keystore and media.

## Decision

Use Kotlin Multiplatform with Compose Multiplatform for all UI and logic. Platform-only APIs go behind ports (interfaces in `core:domain`); Swift-only APIs (AlarmKit, Firebase) are implemented in Swift in `iosApp` and injected.

## Consequences

+ One UI codebase, one test suite, one language for 95 % of code.
+ Screenshot tests on JVM cover both platforms' UI.
− iOS look is Material-based, not native UIKit; acceptable for this app.
− Some iOS APIs need Swift bridges.
