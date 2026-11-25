# ADR-0005: Apache License 2.0

- Status: Accepted
- Date: 2026-11-25

## Context

The project is open source; the maintainer wants maximum reuse with a patent grant.

## Decision

License all code under Apache-2.0. Dependencies must be Apache-2.0-compatible (MIT, BSD, ISC, Apache-2.0, OFL for fonts). Third-party data (e.g. WHO growth standards) needs a licence check before bundling.

## Consequences

+ Permissive, patent grant, compatible with Firebase SDK distribution in the `play` build.
− Allows closed forks.
