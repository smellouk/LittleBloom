package io.github.smellouk.littlebloom.core.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

public enum class ThemeMode { SYSTEM, LIGHT, DARK, NIGHT }

/**
 * The tab a fresh launch opens on (SCREENS.md §10 "Start page"). Returning from the background
 * keeps the current screen; first onboarding completion always lands on Home.
 */
public enum class StartPage { HOME, FEEDING }

public enum class LegalDocument { DISCLAIMER, TERMS, PRIVACY }

public data class LegalConsent(
    val document: LegalDocument,
    val version: Int,
    val acceptedAt: Instant,
)

/**
 * Onboarding progress (PRD FR-14, four steps since v1.3). Persisted by name; names of removed steps
 * are migrated when settings are read (see the settings repository).
 */
public enum class OnboardingStep {
    WELCOME,
    DISCLAIMER,
    TERMS_PRIVACY,
    BABY_PROFILE,
    DONE,
}

public data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val onboardingStep: OnboardingStep = OnboardingStep.WELCOME,
    val crashReportingEnabled: Boolean = false,
    val backupReminderInterval: Duration? = 7.days,
    val lastBackupAt: Instant? = null,
    val lastSeenVersionCode: Int? = null,
    val appLockEnabled: Boolean = false,
    val secureScreenEnabled: Boolean = false,
    /** First time the main app was shown; starts the 7 days before the backup tip (PRD FR-14). */
    val firstUseAt: Instant? = null,
    /** The parent closed the Home backup tip; it isn't shown again. */
    val backupTipDismissed: Boolean = false,
    /** Where a fresh launch opens (Settings → Start page). */
    val startPage: StartPage = StartPage.HOME,
    /**
     * The baby whose data the main screens show (PRD FR-25). Null or unknown falls back to the
     * first non-archived baby.
     */
    val activeBabyId: RecordId? = null,
    /** Include the baby name in lock-screen alerts (on by default to distinguish twins). */
    val showBabyNameOnLockScreen: Boolean = true,
) {
    public val onboardingCompleted: Boolean get() = onboardingStep == OnboardingStep.DONE
}
