# ADR-0002: Offline-only, no backend, no sync in MVP

- Status: Accepted
- Date: 2026-11-25

## Context

Privacy of child health data, zero running cost, and simplicity. Shared parent access was in the original PRD but requires sync.

## Decision

No backend, no accounts, no sync. Shared parent access is deferred (PRD §9). Data hand-over between phones is possible via encrypted backup/restore. Records still use UUIDs, `updated_at` and soft deletes so device-to-device sync can be added later without a data migration.

## Consequences

+ No server, no GDPR processor agreements for health data, no attack surface on the network.
− Each parent's phone has separate data unless they restore a backup.
− Data loss risk if the phone is lost → backup is a Must-have.
