# Reminder engine

Feeding reminders are the core feature and the most failure-prone part of the app: mobile OSes
actively work against background alarms. This document is the spec; `ReminderPlannerTest` is its
executable form.

## 1. Model

**Per baby (PRD FR-25).** Every baby has its own `ReminderPlan` and `ReminderState` (one row each,
keyed by `baby_id`) and its own alarms. Everything below applies to each non-archived baby
separately, with that baby's feedings only. Archived and deleted babies have no alarms.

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

`ReminderCoordinator` (domain) observes the baby list and, per baby, plan + feedings + reminder
state, and calls `AlarmScheduler` with the baby id (and name, for the alert text). `reconcile()`
covers every baby: non-archived ones are scheduled, archived ones and babies that disappeared
(deleted) get both slots and their upcoming alarms cancelled. `onAlarmFired`, `snooze` and
`startFeedingFromReminder` take the baby id and touch only that baby; an alarm of a deleted or
archived baby is stale (returns false, cancelled). Starting a feed from one baby's reminder never
stops another baby's running feed (tandem).

| Trigger | Action |
|---|---|
| Feeding started/finished/edited/deleted | recompute → `schedule(PLANNED, at)` or `cancel(PLANNED)` |
| Plan changed | recompute |
| Alarm fired | record `lastFiredAnchor`, show alert, recompute (next fixed time) |
| Snooze tapped | `schedule(SNOOZE, now + snoozeDuration)` — planned alarm untouched |
| "Start feeding" tapped on alert | start feeding (→ recompute), cancel SNOOZE |
| Boot / time change / tz change / app update / app start | recompute everything |

Two alarm slots per baby: `PLANNED` and `SNOOZE`. An OS alarm is identified by **baby id +
slot**; scheduling is idempotent (same baby and slot replaces) and never touches another baby.

| Port | Signature |
|---|---|
| `AlarmScheduler` | `schedule(babyId, babyName, slot, at)`, `cancel(babyId, slot)` |
| `UpcomingAlarmScheduler` (iOS) | `scheduleUpcoming(babyId, babyName, at)`, `cancelUpcoming(babyId)` |
| `ReminderActions` | `reconcile()`, `onAlarmFired(babyId, slot)`, `snooze(babyId, d)`, `startFeedingFromReminder(babyId, side)`, `babyName(babyId)` |
| `ReminderNotifier` | `showReminder(babyId, babyName, side)`, `cancelReminder(babyId)`, `showRunningFeeding(babyId, babyName?, …)`, `hideRunningFeeding(babyId)` |

Alert copy names the baby by default: "Feeding reminder · Mila" / "Still-Erinnerung · Mila".
Settings → Privacy → “Show baby’s name on the lock screen” is on by default. Off: Android
notifications (including ongoing feeds) use `VISIBILITY_PRIVATE` and a public version with no
name; the full-screen alarm name appears after unlock and disappears again when locked. iOS
notifications, AlarmKit titles and ongoing feeding Live Activities omit names. A privacy change
updates active feeding sessions on the Lock Screen and Dynamic Island. The coordinator passes an empty display
name to the scheduling ports when off; baby ids, slot ids, times and action routing are unchanged.
Changing the setting reschedules PLANNED, SNOOZE and upcoming fixed-time alerts and silently
refreshes posted Android notifications. iOS replaces upcoming titles even if their dates match;
old delivered named notifications are cleared when applying the hidden-name choice. Alerts of
different babies never replace each other.

## 4. Platform implementation

Android reminder and ongoing feeding notifications use the selected design’s accent and family
thumbnail. A running timer's notification (Android) and Live Activity (iOS) instead look like the
Home Screen widget: theme artwork, ticking time, and buttons for Left, Right, Pause / Resume and Stop
(sleep: Pause / Resume and Stop). Reminder alerts keep the system design, which every phone, watch and
screen reader knows. Newly scheduled iOS local notifications attach the bundled family image and AlarmKit
uses the scheduled baby’s accent. Both platforms look up the baby named on the alert, including their Night collection. The OS controls how much artwork a particular notification view shows.

### Android

- `AlarmManager.setAlarmClock(info, pendingIntent)` — exempt from Doze, shows alarm icon.
- Requires `SCHEDULE_EXACT_ALARM` (user-granted, Android 12+). **Do not** use `USE_EXACT_ALARM`
  (Play policy restricts it to alarm-clock apps).
  If not granted → fall back to `setAndAllowWhileIdle` (inexact) **and** show the dashboard
  warning banner.
- **Per-baby ids.** PendingIntent request codes and notification ids come from
  `ReminderRequestCodes`: each baby id gets a small number the first time it is seen (persisted in
  the SharedPreferences file `lb_reminder_request_codes`, never reused), and every code is
  `base + number × 10 + offset` with separate bases for alarms, notifications and notification
  actions — stable across restarts and collision-free (a hash of the id could collide). Intents
  carry the baby id (`EXTRA_BABY_ID`; the alarm screen gets `EXTRA_ALARM_BABY_ID`).
- **Upgrade from the single-baby version:** its alarms (request codes 1001/1002, no baby id) are
  cancelled the first time the scheduler is used; an old alarm or notification action that still
  arrives without a baby id is handled for the active baby.
- `ReminderAlarmReceiver` calls `ReminderActions.onAlarmFired(babyId, slot)` and, if not stale, posts that baby's notification on channel `feeding_reminders`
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
  SNOOZE slot) rather than AlarmKit's built-in countdown. One stable UUID per **baby and slot**
  (name-based, SHA-256 of `babyId|slot`), so re-scheduling replaces it and babies never collide;
  the metadata and both intents carry the baby id. A registry in `UserDefaults`
  (`reminder.alarmKit.registry`: alarm id → baby id, slot, upcoming) routes a ringing alarm to its
  baby; alarms not in it are from the single-baby version and are cancelled once. Tapping the alarm opens the app; a `StartFeedingIntent` App Intent exists for
  Shortcuts/Siri. Requires `NSAlarmKitUsageDescription` and user authorization, requested the
  first time a reminder is scheduled while the app is in the foreground.
- **iOS 17–25, or iOS 26 with AlarmKit not authorized:** notification ids are
  `…reminder.<babyId>.<slot>` and `userInfo` carries `slot` and `babyId`; ids of the single-baby
  version (`…reminder.PLANNED`, `…reminder.upcoming.<seconds>`) are removed once.
  `UNUserNotificationCenter` with
  `interruptionLevel = .timeSensitive` (Time Sensitive Notifications capability) and the default
  sound; category with "Start feeding" and "Snooze". Cannot bypass the mute switch — the UI must
  say so. A slot only ever lives in one backend.
- **Upcoming fixed times:** neither backend wakes the app when an alarm fires, so the next fixed
  time would only be scheduled the next time the app runs. iOS therefore also binds the optional
  `UpcomingAlarmScheduler` port: on every reconcile the coordinator passes the next fixed-time
  occurrences of each baby (`ReminderPlanner.upcomingFixedTimes`: within 7 days after the
  reminders resume, DST-safe, skipping a pause, empty when disabled) minus the instant already in
  that baby's PLANNED slot. The limit of 30 is shared by the non-archived babies
  (`ReminderCoordinator.upcomingLimitFor`: 30 / babies, at least 4), so PLANNED + SNOOZE +
  upcoming of every baby stays below iOS's limit of 64 pending local notifications (one baby:
  32, twins: 2 × 17). Swift replaces that baby's set of upcoming alarms with the list (diffed, one
  id per baby and instant; AlarmKit UUIDs from `babyId|epochSeconds`, notifications with id
  `…reminder.upcoming.<babyId>.<epochSeconds>`), each firing as that baby's PLANNED, so its
  delivery is recorded through `onAlarmFired(babyId, PLANNED)`. Dates AlarmKit refuses fall back
  to notifications. Android doesn't bind the port.
- **Opening the alarm screen:** a tap on the notification body records the delivery and calls
  `IosReminderBridge.openAlarmScreen()` (→ `PendingAppIntent.requestAlarmScreen()`, as on
  Android). AlarmKit doesn't tell the app it was opened from an alarm; if one of our alarms is
  ringing when the app becomes active, the app stops it, records it and shows the alarm screen
  instead.
- Implemented in Swift in `iosApp` as `IosAlarmBackend` (plain-string baby ids; Kotlin value
  classes don't reach Swift as types), bound to `AlarmScheduler` / `UpcomingAlarmScheduler` in
  `KoinIos`; actions reach `ReminderActions` via `IosReminderBridge` (shared iosMain) with the
  baby id stored with the alarm (nil = active baby). See `iosApp/README.md`.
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
last feeding. Per baby (`ReminderCoordinatorMultiBabyTest`): twins scheduled from their own plans
and feedings; one baby's fire/snooze/feeding never touches the other; tandem start; archived and
deleted babies cancelled; unknown baby is stale; upcoming limit shared. Privacy: absent preference
keeps names on; turning it off reschedules planned/snooze/upcoming alerts without changing times
or baby routing; posted Android notifications get a generic public version without ringing again;
the full-screen ViewModel hides/reveals the name as keyguard state changes. Settings persistence,
ViewModel toggle and EN/DE screenshots (including 200 % text) cover the preference itself.

**Instrumented (Android):** alarm registered with `AlarmManager` (via `ShadowAlarmManager` in
Robolectric + one emulator test); boot receiver reschedules.

**Manual release checklist (real devices):** Pixel (stock), Samsung (One UI), Xiaomi (HyperOS),
iPhone on iOS 26 and on iOS 17/18. Scenarios: app swiped away, phone locked 2 h, Do-Not-Disturb,
reboot, silent switch (iOS), low battery mode. With the name preference off, check notification,
AlarmKit and Android full-screen copy while locked; unlock/relock Android and check both twins’
actions still route correctly. Change the preference with upcoming alerts already scheduled and
check those titles too (including iOS notification fallback).

**E2E (Maestro):** debug-only setting "Fire test reminder in 10 s" → assert notification and
"Start feeding" action.

### Daily quiet hours (1.1)

Each baby can have an optional start and end time in local device time. The start is inclusive and the end is exclusive. A range can cross midnight. Fixed reminders within the range are skipped, including pre-scheduled iOS notifications. An interval or snooze that comes due during quiet hours can fire once when quiet hours end. A one-time pause can be used alongside this daily schedule. Quiet hours affect reminders only.
