package io.github.smellouk.littlebloom.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.LbChartPoint
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipOption
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipSet
import io.github.smellouk.littlebloom.core.designsystem.component.LbCompactFeedingCard
import io.github.smellouk.littlebloom.core.designsystem.component.LbDayHeader
import io.github.smellouk.littlebloom.core.designsystem.component.LbDialogContent
import io.github.smellouk.littlebloom.core.designsystem.component.LbEmergencyAction
import io.github.smellouk.littlebloom.core.designsystem.component.LbEmergencyCallButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbEmergencyCallout
import io.github.smellouk.littlebloom.core.designsystem.component.LbEmergencyEntryRow
import io.github.smellouk.littlebloom.core.designsystem.component.LbEmptyState
import io.github.smellouk.littlebloom.core.designsystem.component.LbExtendedFab
import io.github.smellouk.littlebloom.core.designsystem.component.LbFeedingStartBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbFeedingTimer
import io.github.smellouk.littlebloom.core.designsystem.component.LbFeedingTimerLabels
import io.github.smellouk.littlebloom.core.designsystem.component.LbIconBubble
import io.github.smellouk.littlebloom.core.designsystem.component.LbIllustration
import io.github.smellouk.littlebloom.core.designsystem.component.LbLegalDocumentContainer
import io.github.smellouk.littlebloom.core.designsystem.component.LbLineChart
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavIcons
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavItem
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavigationBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavigationRow
import io.github.smellouk.littlebloom.core.designsystem.component.LbNightModeToggle
import io.github.smellouk.littlebloom.core.designsystem.component.LbNotMedicalDeviceLink
import io.github.smellouk.littlebloom.core.designsystem.component.LbOnboardingScaffold
import io.github.smellouk.littlebloom.core.designsystem.component.LbPermissionBanner
import io.github.smellouk.littlebloom.core.designsystem.component.LbPermissionBannerCompact
import io.github.smellouk.littlebloom.core.designsystem.component.LbPermissionProblem
import io.github.smellouk.littlebloom.core.designsystem.component.LbPrimaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbQuickActionTile
import io.github.smellouk.littlebloom.core.designsystem.component.LbReminderCard
import io.github.smellouk.littlebloom.core.designsystem.component.LbReminderContent
import io.github.smellouk.littlebloom.core.designsystem.component.LbReminderState
import io.github.smellouk.littlebloom.core.designsystem.component.LbRunningChip
import io.github.smellouk.littlebloom.core.designsystem.component.LbSecondaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbSectionHeader
import io.github.smellouk.littlebloom.core.designsystem.component.LbSheetHeader
import io.github.smellouk.littlebloom.core.designsystem.component.LbStatCard
import io.github.smellouk.littlebloom.core.designsystem.component.LbStepProgressIndicator
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextField
import io.github.smellouk.littlebloom.core.designsystem.component.LbTimelineRow
import io.github.smellouk.littlebloom.core.designsystem.component.LbTimerControlsBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbTimerDisplay
import io.github.smellouk.littlebloom.core.designsystem.component.LbTopAppBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbUndoSnackbar
import io.github.smellouk.littlebloom.core.designsystem.component.LbWhatsNewCard
import io.github.smellouk.littlebloom.core.designsystem.component.LbWhatsNewItem
import io.github.smellouk.littlebloom.core.designsystem.component.lbLegalTextStyles
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.screenshot.AllLocales
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LB_SMALL_DEVICE_QUALIFIERS
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.core.designsystem.theme.LbRecordType
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.model.BreastSide
import org.junit.Test
import java.util.Locale
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Every design-system component in Light / Dark / Night. Labels are fixtures (features own the
 * real strings); components where German expansion matters are also captured in DE, key ones at
 * font scale 2.0.
 */
class ComponentScreenshotTest : LbScreenshotTest() {
    @Test
    fun basics() =
        captureThemed("component/basics", locales = EN) {
            Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
                LbSectionHeader("Today", action = { LbTextButton("See all", onClick = {}) })
                Row(horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
                    LbRecordType.entries.forEach { LbIconBubble(it) }
                }
                LbDayHeader("Yesterday")
                LbPrimaryButton("Stop & save", onClick = {}, icon = LbIcons.Stop)
                LbSecondaryButton("Pause", onClick = {}, icon = LbIcons.Pause)
                LbTextButton("Later", onClick = {})
            }
        }

    @Test
    fun topAppBar() =
        captureThemed("component/top_app_bar", locales = AllLocales, fontScales = KEY_SCALES) {
            Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
                LbTopAppBar(
                    title = l("Home", "Start"),
                    centered = true,
                    emergencyAction = {
                        LbEmergencyAction(
                            l("Emergency", "Notfall"),
                            l("Emergency information", "Notfall-Informationen"),
                            onClick = {},
                        )
                    },
                    actions = { LbNightModeToggle(isNight = false, contentDescription = "Night mode", onToggle = {}) },
                )
            }
        }

    @Test
    fun navigationBar() =
        captureThemed("component/navigation_bar", locales = AllLocales) {
            LbNavigationBar(
                items =
                    listOf(
                        LbNavItem(0, l("Home", "Start"), LbNavIcons.Home),
                        LbNavItem(
                            1,
                            l("Feeding", "Stillen"),
                            LbNavIcons.Feeding,
                            showDot = true,
                            dotDescription = "Timer running",
                        ),
                        LbNavItem(2, l("Symptoms", "Symptome"), LbNavIcons.Symptoms),
                        LbNavItem(3, l("Growth", "Wachstum"), LbNavIcons.Growth),
                        LbNavItem(4, l("Settings", "Optionen"), LbNavIcons.Settings),
                    ),
                selectedKey = 1,
                onSelect = {},
            )
        }

    @Test
    fun feedingStartBar() =
        captureThemed("component/feeding_start_bar", locales = AllLocales, fontScales = KEY_SCALES, padding = 0) {
            LbFeedingStartBar(
                startLeftLabel = l("Start left", "Links starten"),
                startRightLabel = l("Start right", "Rechts starten"),
                onStart = {},
                contextLabel = l("Last finished: Left", "Zuletzt beendet: Links"),
            )
        }

    @Test
    fun quickActionsAndStats() =
        captureThemed("component/quick_actions_stats", locales = EN) {
            Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.cardGap)) {
                Row(horizontalArrangement = Arrangement.spacedBy(LbSpacing.cardGap)) {
                    LbQuickActionTile(
                        "Log diaper",
                        LbRecordType.DiaperWet,
                        onClick = {},
                        icon = LbIcons.Diaper,
                        modifier = Modifier.weight(1f),
                    )
                    LbQuickActionTile(
                        "Sleeping · 42 min",
                        LbRecordType.Sleep,
                        onClick = {},
                        modifier = Modifier.weight(1f),
                        showChevron = true,
                        action = { LbSecondaryButton("Stop & save", onClick = {}) },
                    )
                }
                LbQuickActionTile(
                    "Feeding history",
                    LbRecordType.Feeding,
                    onClick = {},
                    icon = LbIcons.Timer,
                    showChevron = true,
                )
                LbNavigationRow("Emergency information", LbIcons.Emergency, onClick = {})
                Row(horizontalArrangement = Arrangement.spacedBy(LbSpacing.cardGap)) {
                    LbStatCard(
                        "Feedings today",
                        "6",
                        LbRecordType.Feeding,
                        onClick = {},
                        modifier = Modifier.weight(1f),
                    )
                    LbStatCard(
                        "Diapers today",
                        "4 wet · 2 dirty",
                        LbRecordType.DiaperDirty,
                        onClick = {},
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(LbSpacing.cardGap)) {
                    LbStatCard(
                        "Latest weight",
                        "4.21 kg",
                        LbRecordType.Growth,
                        onClick = {},
                        meta = "Mon 24 Nov",
                        modifier = Modifier.weight(1f),
                    )
                    LbStatCard(
                        "Sleep today",
                        "No sleep recorded",
                        LbRecordType.Sleep,
                        onClick = {},
                        valueIsPlaceholder = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

    @Test
    fun timeline() =
        captureThemed("component/timeline", locales = AllLocales, fontScales = KEY_SCALES) {
            Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
                LbDayHeader("Today")
                LbTimelineRow(
                    "Feeding · L 12 min, R 8 min",
                    "14:30",
                    LbRecordType.Feeding,
                    onClick = {},
                    supporting = "Interval to previous: 2 h 40 min",
                    onMoreClick = {},
                    moreContentDescription = "More options",
                )
                LbTimelineRow("Diaper · wet", "13:05", LbRecordType.DiaperWet, onClick = {
                }, onMoreClick = {}, moreContentDescription = "More options")
                LbTimelineRow("Diaper · dirty", "12:40", LbRecordType.DiaperDirty, onClick = {
                }, onMoreClick = {}, moreContentDescription = "More options")
                LbTimelineRow("Sleep", "11:00", LbRecordType.Sleep, onClick = {}, supporting = "1 h 20 min")
                LbTimelineRow(
                    l("Noisy breathing", "Geräuschvolle Atmung"),
                    "10:12",
                    LbRecordType.Symptom,
                    onClick = {},
                    supporting = "While feeding",
                )
                LbTimelineRow("Weight", "09:00", LbRecordType.Growth, onClick = {}, supporting = "4.21 kg")
            }
        }

    @Test
    fun feedingTimer() =
        captureThemed("component/feeding_timer", locales = AllLocales, fontScales = KEY_SCALES) {
            LbFeedingTimer(
                total = 1.hours + 5.minutes + 12.seconds,
                leftTime = 45.minutes + 12.seconds,
                rightTime = 20.minutes,
                activeSide = BreastSide.LEFT,
                labels =
                    LbFeedingTimerLabels(
                        leftLabel = l("Left", "Links"),
                        rightLabel = l("Right", "Rechts"),
                        activeLabel = l("Active", "Aktiv"),
                        tapToSwitchLabel = l("Tap to switch", "Tippen zum Wechseln"),
                    ),
                timerContentDescription = "Feeding, left active",
                onSwitchSide = {},
                status = { LbRunningChip(l("Running", "Läuft")) },
            )
        }

    /**
     * Worst case from DESIGN_SYSTEM.md §10: 360 × 640 dp, DE, 200 %. The timer scrolls behind the
     * pinned controls; Stop must stay visible.
     */
    @Test
    fun feedingTimerSmallScreen() =
        captureThemed(
            "component/feeding_timer_small_screen",
            locales = AllLocales,
            fontScales = KEY_SCALES,
            padding = 0,
            device = LB_SMALL_DEVICE_QUALIFIERS,
        ) {
            Scaffold(
                bottomBar = {
                    LbTimerControlsBar(
                        pauseLabel = l("Pause", "Pausieren"),
                        resumeLabel = l("Resume", "Fortsetzen"),
                        stopLabel = l("Stop & save", "Stoppen und speichern"),
                        paused = false,
                        onPauseResume = {},
                        onStop = {},
                    )
                },
            ) { insets ->
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(insets)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                ) {
                    LbFeedingTimer(
                        total = 1.hours + 5.minutes + 12.seconds,
                        leftTime = 45.minutes + 12.seconds,
                        rightTime = 20.minutes,
                        activeSide = BreastSide.LEFT,
                        labels =
                            LbFeedingTimerLabels(
                                leftLabel = l("Left", "Links"),
                                rightLabel = l("Right", "Rechts"),
                                activeLabel = l("Active", "Aktiv"),
                                tapToSwitchLabel = l("Tap to switch", "Tippen zum Wechseln"),
                            ),
                        timerContentDescription = "Feeding, left active",
                        onSwitchSide = {},
                    )
                }
            }
        }

    /** Digits that don't fit the width reflow into labelled rows (DESIGN_SYSTEM.md §3.2). */
    @Test
    fun timerDisplayReflow() =
        captureThemed("component/timer_display_reflow", locales = AllLocales, fontScales = KEY_SCALES) {
            Box(Modifier.width(240.dp)) {
                LbTimerDisplay(1.hours + 5.minutes + 12.seconds, contentDescription = "1 hour 5 minutes 12 seconds")
            }
        }

    @Test
    fun feedingTimerShort() =
        captureThemed("component/feeding_timer_short", locales = EN) {
            LbFeedingTimer(
                total = 12.minutes + 47.seconds,
                leftTime = 12.minutes + 47.seconds,
                rightTime = 0.seconds,
                activeSide = null,
                labels = LbFeedingTimerLabels("Left", "Right", "Active", "Tap to switch"),
                timerContentDescription = "Feeding, paused",
                onSwitchSide = {},
            )
        }

    @Test
    fun timerControls() =
        captureThemed("component/timer_controls", locales = EN, padding = 0) {
            Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
                LbCompactFeedingCard(
                    title = "Feeding · Left",
                    elapsed = 12.minutes + 47.seconds,
                    elapsedDescription = "12 minutes 47 seconds",
                    viewLabel = "View timer",
                    onView = {},
                    switchLabel = "Switch to right",
                    stopLabel = "Stop & save",
                    onSwitch = {},
                    onStop = {},
                )
                LbTimerControlsBar("Pause", "Resume", "Stop & save", paused = false, onPauseResume = {}, onStop = {})
            }
        }

    @Test
    fun reminderCards() =
        captureThemed("component/reminder_cards", locales = EN) {
            Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
                LbReminderCard(
                    LbReminderContent(
                        LbReminderState.Scheduled,
                        listOf("Snoozed alert: today 14:40", "Scheduled reminder: tomorrow 01:30"),
                        qualifier = "Sound may be blocked",
                        qualifierActionLabel = "Check settings",
                        onQualifierAction = {},
                    ),
                    onClick = {},
                )
                LbReminderCard(
                    LbReminderContent(
                        LbReminderState.NotSetUp,
                        listOf("Reminders not set up"),
                        actionLabel = "Set up",
                        onAction = {},
                    ),
                )
                LbReminderCard(
                    LbReminderContent(
                        LbReminderState.Off,
                        listOf("Reminders are off"),
                        actionLabel = "Turn on",
                        onAction = {},
                    ),
                )
                LbReminderCard(
                    LbReminderContent(
                        LbReminderState.Paused,
                        listOf("Paused until tomorrow 06:00"),
                        actionLabel = "Resume",
                        onAction = {},
                    ),
                    onClick = {},
                )
                LbReminderCard(
                    LbReminderContent(
                        LbReminderState.NoneScheduled,
                        listOf("No reminder scheduled · set after the next feeding"),
                    ),
                )
            }
        }

    @Test
    fun permissionBanner() =
        captureThemed("component/permission_banner", locales = AllLocales, fontScales = KEY_SCALES) {
            Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.cardGap)) {
                LbPermissionBannerCompact(
                    title = l("Reminders may not ring", "Erinnerungen klingeln eventuell nicht"),
                    summary = l("2 settings to check", "2 Einstellungen prüfen"),
                    actionLabel = l("Check", "Prüfen"),
                    onAction = {},
                )
                LbPermissionBanner(
                    title = l("Reminders may not ring", "Erinnerungen klingeln eventuell nicht"),
                    problems =
                        listOf(
                            LbPermissionProblem(
                                l("Notifications are off", "Benachrichtigungen sind aus"),
                                l("Open settings", "Einstellungen öffnen"),
                            ) {
                            },
                            LbPermissionProblem(
                                l("Exact alarms are not allowed", "Exakte Wecker sind nicht erlaubt"),
                                l("Open settings", "Einstellungen öffnen"),
                            ) {
                            },
                        ),
                    footnote =
                        l(
                            "Silent mode, Do Not Disturb and some battery savers can still delay reminders.",
                            "Lautlos, Nicht stören und manche Energiesparmodi können Erinnerungen trotzdem verzögern.",
                        ),
                )
            }
        }

    @Test
    fun emergency() =
        captureThemed("component/emergency", locales = AllLocales, fontScales = KEY_SCALES) {
            Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.cardGap)) {
                LbEmergencyCallButton(l("Call 112", "112 anrufen"), onClick = {})
                LbEmergencyEntryRow(l("Emergency information", "Notfall-Informationen"), onClick = {})
                LbEmergencyAction(l("Emergency", "Notfall"), "Emergency information", onClick = {})
                LbNotMedicalDeviceLink(l("Not a medical device", "Keine medizinische App"), onClick = {})
            }
        }

    @Test
    fun emptyState() =
        captureThemed("component/empty_state", locales = EN) {
            LbEmptyState(
                title = "No feedings recorded yet today.",
                body = "Start a feeding with the buttons below.",
                illustration = LbIllustration.EmptyFeeding,
                actionLabel = "Start feeding",
                onAction = {},
            )
        }

    @Test
    fun dialog() =
        captureThemed("component/dialog", locales = EN) {
            Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.cardGap)) {
                LbDialogContent(
                    title = "Turn off reminders?",
                    text = "You won't get feeding reminders until you turn them on again.",
                    confirmLabel = "Turn off",
                    dismissLabel = "Cancel",
                    onConfirm = {},
                    onDismiss = {},
                )
                LbDialogContent(
                    title = "Delete attachment?",
                    text = "The photo is removed permanently.",
                    confirmLabel = "Delete",
                    dismissLabel = "Cancel",
                    onConfirm = {},
                    onDismiss = {},
                    destructive = true,
                )
            }
        }

    @Test
    fun snackbar() =
        captureThemed("component/snackbar", locales = EN) {
            LbUndoSnackbar("Feeding saved · 20 min", "Undo", onUndo = {})
        }

    @Test
    fun onboarding() =
        captureThemed("component/onboarding_scaffold", locales = AllLocales) {
            Box(Modifier.height(560.dp)) {
                LbOnboardingScaffold(
                    stepText = l("Step 5 of 7", "Schritt 5 von 7"),
                    currentStep = 5,
                    totalSteps = 7,
                    primaryLabel = l("Allow notifications", "Benachrichtigungen erlauben"),
                    onPrimary = {},
                    secondaryLabel = l("Later", "Später"),
                    onSecondary = {},
                    onBack = {},
                    backContentDescription = "Back",
                    trailingActions = {
                        LbNightModeToggle(isNight = false, contentDescription = "Night mode", onToggle = {})
                        LbEmergencyAction(l("Emergency", "Notfall"), "Emergency information", onClick = {})
                    },
                ) {
                    Text(
                        l(
                            "Reminders help you keep track of feedings.",
                            "Erinnerungen helfen dir, den Überblick über das Stillen zu behalten.",
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

    @Test
    fun stepProgress() =
        captureThemed("component/step_progress", locales = EN) {
            LbStepProgressIndicator(currentStep = 3, totalSteps = 7, contentDescription = "Step 3 of 7")
        }

    @Test
    fun legalDocument() =
        captureThemed("component/legal_document", locales = EN) {
            LbLegalDocumentContainer(meta = "Version 1 · updated 25.11.2026") {
                val s = lbLegalTextStyles()
                Text("1. What this app is", style = s.heading)
                Text(
                    "Little Bloom helps you organise everyday care for your baby. " +
                        "It is additional support, not a medical app, and it does not replace your paediatrician or midwife.",
                    style = s.body,
                )
                LbEmergencyCallout {
                    Text("In an emergency, call 112 immediately.", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

    @Test
    fun inputs() =
        captureThemed("component/inputs", locales = EN) {
            Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.cardGap)) {
                LbChipSet(
                    options =
                        listOf(
                            LbChipOption(1, "Noisy breathing", LbIcons.Symptom),
                            LbChipOption(2, "Spit-up"),
                            LbChipOption(3, "Feeding difficulty"),
                            LbChipOption(4, "Other"),
                        ),
                    selected = setOf(1),
                    onToggle = {},
                )
                LbChipSet(
                    options =
                        listOf(
                            LbChipOption(0, "Now"),
                            LbChipOption(15, "−15 min"),
                            LbChipOption(30, "−30 min"),
                            LbChipOption(60, "−1 h"),
                        ),
                    selected = setOf(0),
                    onToggle = {},
                )
                LbTextField("4,2", {}, label = "Weight", suffix = "kg")
                LbTextField("abc", {}, label = "Length", suffix = "cm", errorMessage = "Enter a number, e.g. 54,5")
                LbSheetHeader("Diaper", "Close", onClose = {})
            }
        }

    @Test
    fun whatsNewAndFab() =
        captureThemed("component/whats_new_fab", locales = AllLocales, fontScales = KEY_SCALES) {
            Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.cardGap)) {
                LbWhatsNewCard(
                    title = "What's new",
                    items =
                        listOf(
                            LbWhatsNewItem(LbIcons.NightMode, "Night theme", "Warm, dim colours for night feeds."),
                            LbWhatsNewItem(
                                LbIcons.Backup,
                                "Encrypted backup",
                                "Save all records to a file only you can open.",
                            ),
                        ),
                    allUpdatesLabel = "All updates",
                    onAllUpdates = {},
                    gotItLabel = "Got it",
                    onGotIt = {},
                    closeContentDescription = "Close",
                    onClose = {},
                )
                LbExtendedFab(l("Add past feeding", "Vergangenes Stillen hinzufügen"), LbIcons.Feeding, onClick = {})
            }
        }

    @Test
    fun lineChart() =
        captureThemed("component/line_chart", locales = EN) {
            LbLineChart(
                points =
                    listOf(
                        LbChartPoint(0f, 3.4f),
                        LbChartPoint(7f, 3.6f),
                        LbChartPoint(14f, 3.9f),
                        LbChartPoint(21f, 4.2f),
                    ),
                references = listOf(listOf(LbChartPoint(0f, 3.3f), LbChartPoint(21f, 4.4f))),
            )
        }

    @Test
    fun icons() =
        captureThemed("component/icons", locales = EN) {
            Row(horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
                listOf(
                    LbIcons.Feeding,
                    LbIcons.Diaper,
                    LbIcons.DiaperWet,
                    LbIcons.DiaperDirty,
                    LbIcons.Sleep,
                    LbIcons.Symptom,
                    LbIcons.Weight,
                    LbIcons.Emergency,
                ).forEach { icon ->
                    LbIconBubble(
                        icon,
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
}

private val KEY_SCALES = listOf(1f, 2f)

/** Picks the fixture label for the locale being captured. */
private fun l(en: String, de: String): String = if (Locale.getDefault().language == "de") de else en
