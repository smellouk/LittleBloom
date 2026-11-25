# ADR-0007: Reminder alarm strategy

- Status: Accepted
- Date: 2026-11-25

## Context

Reminders are the core feature; OSes restrict background work.

## Decision

Android: `AlarmManager.setAlarmClock` with user-granted `SCHEDULE_EXACT_ALARM` (not `USE_EXACT_ALARM`), high-importance channel, full-screen intent when allowed, reschedule on boot/time change/update. iOS 26+: AlarmKit; iOS 17–25: time-sensitive local notifications. A pure `ReminderPlanner` computes the next time; two alarm slots (PLANNED, SNOOZE). A permission health banner surfaces anything that blocks alarms. Details: docs/REMINDERS.md.

## Consequences

+ Most reliable option available without being classified as an alarm-clock app.
− On iOS < 26 reminders can't break through the silent switch; communicated in UI.
