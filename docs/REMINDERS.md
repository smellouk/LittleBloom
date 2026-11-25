# Reminder engine

Feeding reminders are the core feature and the most failure-prone part of the app: mobile OSes
actively work against background alarms. This document is the spec; `ReminderPlannerTest` is its
executable form.

## 1. Model

```kotlin
data class ReminderPlan(
    val enabled: Boolean,
    val interval: Duration?,            // null = interval mode off. No default — parents set it.
    val intervalAnchor: Anchor,         // START (default) or END of last feeding
    val fixedTimes: List<LocalTime>,    // daily times, may be empty
    val pausedUntil: Instant?,
)
```

## 2. Planner (pure function, `core:domain`)

```kotlin
fun nextReminder(plan, lastFeeding: Feeding?, ongoingFeeding: Boolean, now: Instant,
                 tz: TimeZone, lastFiredAnchor: Instant?): Instant?
```

Rules, in order:

1. `!plan.enabled` → `null`.
2. A feeding is currently running → no interval candidate (fixed times still apply).
3. **Interval candidate** = `anchor(lastFeeding) + interval` (only when `interval != null` and a
   feeding exists).
   - If the candidate is in the past and **has not fired yet** (`lastFiredAnchor != candidate`)
     → fire now (`now`).
   - If it already fired → no interval candidate until a new feeding is logged.
4. **Fixed candidate** = next `fixedTimes` occurrence strictly after `now` in `tz`
   (DST-safe: a non-existent local time is shifted forward; an ambiguous one uses the first).
5. **Pause:** fixed candidates before `pausedUntil` are skipped (take the next occurrence after
   the pause); an interval candidate before `pausedUntil` is moved **to** `pausedUntil`.
6. Result = earliest remaining candidate, or `null`.

Snooze is **not** part of the plan: it's a separate one-off alarm (`snoozeUntil`) and never
modifies or cancels the planned reminder.

## 3. Coordinator

`ReminderCoordinator` (domain) observes plan + feedings + reminder state and calls
`AlarmScheduler`:

| Trigger | Action |
|---|---|
| Feeding started/finished/edited/deleted | recompute → `schedule(PLANNED, at)` or `cancel(PLANNED)` |
| Plan changed | recompute |
| Alarm fired | record `lastFiredAnchor`, show alert, recompute (next fixed time) |
| Snooze tapped | `schedule(SNOOZE, now + snoozeDuration)` — planned alarm untouched |
| "Start feeding" tapped on alert | start feeding (→ recompute), cancel SNOOZE |
| Boot / time change / tz change / app update / app start | recompute everything |

Two alarm slots only: `PLANNED` and `SNOOZE`. Scheduling is idempotent (same slot replaces).

## 4. Platform implementation

### Android

- `AlarmManager.setAlarmClock(info, pendingIntent)` — exempt from Doze, shows alarm icon.
- Requires `SCHEDULE_EXACT_ALARM` (user-granted, Android 12+). **Do not** use `USE_EXACT_ALARM`
  (Play policy restricts it to alarm-clock apps).
  If not granted → fall back to `setAndAllowWhileIdle` (inexact) **and** show the dashboard
  warning banner.
- `ReminderAlarmReceiver` calls `ReminderActions.onAlarmFired` and, if not stale, posts a notification on channel `feeding_reminders`
  (importance HIGH, alarm audio attributes, vibration) with actions *Start feeding* / *Snooze*.
- Full-screen intent (lock-screen alert) when `NotificationManager.canUseFullScreenIntent()`;
  otherwise heads-up notification only + banner explaining how to enable.
- Receivers for `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`
  → recompute.
- Battery optimisation: detect via `PowerManager.isIgnoringBatteryOptimizations`; show OEM-specific
  guidance (link to dontkillmyapp.com) — never request `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`
  silently.

### iOS

- **iOS 26+:** AlarmKit (`AlarmManager.shared.schedule`) — alarm-style alert that breaks through
  Silent/Focus. Stop dismisses (and records the slot as fired); the secondary button is Snooze,
  implemented as a custom App Intent that calls `ReminderActions.snooze` (so the domain owns the
  SNOOZE slot) rather than AlarmKit's built-in countdown. One stable UUID per slot, persisted in
  `UserDefaults`. Tapping the alarm opens the app; a `StartFeedingIntent` App Intent exists for
  Shortcuts/Siri. Requires `NSAlarmKitUsageDescription` and user authorization, requested the
  first time a reminder is scheduled while the app is in the foreground.
- **iOS 17–25, or iOS 26 with AlarmKit not authorized:** `UNUserNotificationCenter` with
  `interruptionLevel = .timeSensitive` (Time Sensitive Notifications capability) and the default
  sound; category with "Start feeding" and "Snooze". Cannot bypass the mute switch — the UI must
  say so. A slot only ever lives in one backend.
- **Upcoming fixed times:** neither backend wakes the app when an alarm fires, so the next fixed
  time would only be scheduled the next time the app runs. iOS therefore also binds the optional
  `UpcomingAlarmScheduler` port: on every reconcile the coordinator passes the next fixed-time
  occurrences (`ReminderPlanner.upcomingFixedTimes`: at most 30, within 7 days after the
  reminders resume, DST-safe, skipping a pause, empty when disabled) minus the instant already in
  the PLANNED slot. Swift replaces its set of upcoming alarms with that list (diffed, one id per
  instant; AlarmKit with fresh UUIDs, notifications with id `…reminder.upcoming.<epochSeconds>`),
  each firing as PLANNED, so its delivery is recorded through `onAlarmFired(PLANNED)`. Dates
  AlarmKit refuses fall back to notifications; PLANNED + SNOOZE + 30 stays below iOS's limit of 64
  pending local notifications. Android doesn't bind the port.
- **Opening the alarm screen:** a tap on the notification body records the delivery and calls
  `IosReminderBridge.openAlarmScreen()` (→ `PendingAppIntent.requestAlarmScreen()`, as on
  Android). AlarmKit doesn't tell the app it was opened from an alarm; if one of our alarms is
  ringing when the app becomes active, the app stops it, records it and shows the alarm screen
  instead.
- Implemented in Swift in `iosApp`, injected as `AlarmScheduler` into Kotlin; actions reach
  `ReminderActions` via `IosReminderBridge` (shared iosMain). See `iosApp/README.md`.
- Recompute on app launch, foreground and on `NSSystemClockDidChange` /
  `NSSystemTimeZoneDidChange`.

## 5. Permission health check

`PermissionStatusProvider.status(): Flow<ReminderHealth>` aggregates everything that can stop an
alarm. The dashboard shows a single non-dismissable banner (while reminders are enabled) with the
most important issue and a button to the right settings screen:

1. Notifications disabled
2. Exact alarms not allowed (Android) / AlarmKit not authorized (iOS 26+)
3. Reminder channel muted (Android) / notification sound off while reminders use notifications (iOS)
4. Full-screen alerts not allowed (Android 14+)
5. Battery optimisation active (Android, informational)

## 6. Test matrix

**Automated (`ReminderPlannerTest`, `ReminderCoordinatorTest`):** interval only; fixed only; both
(earliest wins); anchor START vs END; feeding running; overdue not yet fired; overdue already fired;
pause skips fixed; pause clamps interval; disabled; DST spring-forward / fall-back
(`Europe/Berlin`); midnight wrap; time-zone change; snooze doesn't change PLANNED; editing/deleting
last feeding.

**Instrumented (Android):** alarm registered with `AlarmManager` (via `ShadowAlarmManager` in
Robolectric + one emulator test); boot receiver reschedules.

**Manual release checklist (real devices):** Pixel (stock), Samsung (One UI), Xiaomi (HyperOS),
iPhone on iOS 26 and on iOS 17/18. Scenarios: app swiped away, phone locked 2 h, Do-Not-Disturb,
reboot, silent switch (iOS), low battery mode.

**E2E (Maestro):** debug-only setting "Fire test reminder in 10 s" → assert notification and
"Start feeding" action.
