package io.github.smellouk.littlebloom.core.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

public enum class ThemeMode { SYSTEM, LIGHT, DARK, NIGHT }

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
    /** First time Home was shown; starts the 7 days before the backup tip (PRD FR-14). */
    val firstUseAt: Instant? = null,
    /** The parent closed the Home backup tip; it isn't shown again. */
    val backupTipDismissed: Boolean = false,
) {
    public val onboardingCompleted: Boolean get() = onboardingStep == OnboardingStep.DONE
}
