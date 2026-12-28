package io.github.smellouk.littlebloom.core.data.settings

import com.russhwolf.settings.Settings
import io.github.smellouk.littlebloom.core.domain.common.DispatcherProvider
import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.model.AppSettings
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.OnboardingStep
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.model.VisualDesign
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Non-sensitive app settings in SharedPreferences / NSUserDefaults. This repository is the only
 * writer of these keys, so an in-memory StateFlow mirrors them for observation.
 */
internal class SettingsRepositoryImpl(
    private val settings: Settings,
    private val dispatchers: DispatcherProvider,
) : SettingsRepository {
    private val mutex = Mutex()
    private val state by lazy { MutableStateFlow(read()) }

    override val currentSettings: AppSettings get() = state.value

    override fun observeSettings(): StateFlow<AppSettings> = state.asStateFlow()

    override suspend fun update(transform: (AppSettings) -> AppSettings): Unit =
        mutex.withLock {
            val updated = transform(state.value)
            withContext(dispatchers.io) { write(updated) }
            state.value = updated
        }

    /** Removes every stored setting (Delete all data). */
    suspend fun clear(): Unit =
        mutex.withLock {
            withContext(dispatchers.io) { settings.clear() }
            state.value = AppSettings()
        }

    private fun read(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            measurementSystem = enumOrDefault(settings.getStringOrNull(MEASUREMENT_SYSTEM), defaults.measurementSystem),
            babyThemes = readBabyThemes(),
            visualDesign = enumOrDefault(settings.getStringOrNull(VISUAL_DESIGN), defaults.visualDesign),
            themeMode = enumOrDefault(settings.getStringOrNull(THEME), defaults.themeMode),
            onboardingStep = onboardingStep(settings.getStringOrNull(ONBOARDING_STEP), defaults.onboardingStep),
            crashReportingEnabled = settings.getBoolean(CRASH_REPORTING, defaults.crashReportingEnabled),
            backupReminderInterval =
                when (val seconds = settings.getLongOrNull(BACKUP_REMINDER_SEC)) {
                    null -> defaults.backupReminderInterval
                    BACKUP_REMINDER_OFF -> null
                    else -> seconds.seconds
                },
            lastBackupAt = settings.getLongOrNull(LAST_BACKUP_AT)?.let { Instant.fromEpochMilliseconds(it) },
            lastSeenVersionCode = settings.getIntOrNull(LAST_SEEN_VERSION),
            appLockEnabled = settings.getBoolean(APP_LOCK, defaults.appLockEnabled),
            secureScreenEnabled = settings.getBoolean(SECURE_SCREEN, defaults.secureScreenEnabled),
            firstUseAt = settings.getLongOrNull(FIRST_USE_AT)?.let { Instant.fromEpochMilliseconds(it) },
            backupTipDismissed = settings.getBoolean(BACKUP_TIP_DISMISSED, defaults.backupTipDismissed),
            startPage = enumOrDefault(settings.getStringOrNull(START_PAGE), defaults.startPage),
            activeBabyId = settings.getStringOrNull(ACTIVE_BABY_ID)?.let { RecordId(it) },
            keepScreenOnWhileFeeding =
                settings.getBoolean(
                    KEEP_SCREEN_ON_WHILE_FEEDING,
                    defaults.keepScreenOnWhileFeeding,
                ),
            animationsEnabled = settings.getBoolean(ANIMATIONS, defaults.animationsEnabled),
            careCountry = enumOrDefault(settings.getStringOrNull(CARE_COUNTRY), defaults.careCountry),
            showBabyNameOnLockScreen = settings.getBoolean(SHOW_BABY_NAME, defaults.showBabyNameOnLockScreen),
        )
    }

    private fun readBabyThemes(): Map<RecordId, BabyTheme> =
        buildMap {
            for (key in settings.keys.filter { it.startsWith(BABY_THEME_PREFIX) }) {
                val value = settings.getStringOrNull(key)?.split(',') ?: continue
                if (value.size == 2) {
                    put(
                        RecordId(key.removePrefix(BABY_THEME_PREFIX)),
                        BabyTheme(
                            enumOrDefault(value[0], VisualDesign.OTTER_TIDE),
                            enumOrDefault(value[1], ThemeMode.SYSTEM),
                        ),
                    )
                }
            }
        }

    private fun write(value: AppSettings) {
        val previous = state.value.babyThemes
        (previous.keys - value.babyThemes.keys).forEach { settings.remove(BABY_THEME_PREFIX + it.value) }
        value.babyThemes.forEach { (id, theme) ->
            if (previous[id] !=
                theme
            ) {
                settings.putString(BABY_THEME_PREFIX + id.value, "${theme.design.name},${theme.mode.name}")
            }
        }
        settings.putString(VISUAL_DESIGN, value.visualDesign.name)
        settings.putString(THEME, value.themeMode.name)
        settings.putString(ONBOARDING_STEP, value.onboardingStep.name)
        settings.putBoolean(CRASH_REPORTING, value.crashReportingEnabled)
        settings.putLong(BACKUP_REMINDER_SEC, value.backupReminderInterval?.inWholeSeconds ?: BACKUP_REMINDER_OFF)
        value.lastBackupAt?.let { settings.putLong(LAST_BACKUP_AT, it.toEpochMilliseconds()) }
            ?: settings.remove(LAST_BACKUP_AT)
        value.lastSeenVersionCode?.let { settings.putInt(LAST_SEEN_VERSION, it) } ?: settings.remove(LAST_SEEN_VERSION)
        settings.putBoolean(APP_LOCK, value.appLockEnabled)
        settings.putBoolean(SECURE_SCREEN, value.secureScreenEnabled)
        settings.putString(MEASUREMENT_SYSTEM, value.measurementSystem.name)
        settings.putBoolean(KEEP_SCREEN_ON_WHILE_FEEDING, value.keepScreenOnWhileFeeding)
        settings.putBoolean(ANIMATIONS, value.animationsEnabled)
        settings.putString(CARE_COUNTRY, value.careCountry.name)
        settings.putBoolean(SHOW_BABY_NAME, value.showBabyNameOnLockScreen)
        value.firstUseAt?.let { settings.putLong(FIRST_USE_AT, it.toEpochMilliseconds()) }
            ?: settings.remove(FIRST_USE_AT)
        settings.putBoolean(BACKUP_TIP_DISMISSED, value.backupTipDismissed)
        settings.putString(START_PAGE, value.startPage.name)
        value.activeBabyId?.let { settings.putString(ACTIVE_BABY_ID, it.value) } ?: settings.remove(ACTIVE_BABY_ID)
    }

    /**
     * Steps removed in PRD v1.3 (notifications, crash reports, backup tip) all came after the baby
     * profile, which could only be left by saving it, so a parent stored on one of them is done.
     */
    private fun onboardingStep(
        name: String?,
        default: OnboardingStep,
    ): OnboardingStep =
        if (name in LEGACY_STEPS_AFTER_PROFILE) OnboardingStep.DONE else enumOrDefault(name, default)

    private inline fun <reified E : Enum<E>> enumOrDefault(
        name: String?,
        default: E,
    ): E = name?.let { n -> enumValues<E>().firstOrNull { it.name == n } } ?: default

    private companion object {
        const val BABY_THEME_PREFIX = "baby_theme."
        const val MEASUREMENT_SYSTEM = "measurement_system"
        const val VISUAL_DESIGN = "visual_design"
        const val THEME = "theme_mode"
        const val ONBOARDING_STEP = "onboarding_step"
        val LEGACY_STEPS_AFTER_PROFILE = setOf("NOTIFICATIONS", "CRASH_REPORTING", "BACKUP_TIP")
        const val CRASH_REPORTING = "crash_reporting_enabled"
        const val BACKUP_REMINDER_SEC = "backup_reminder_interval_sec"
        const val BACKUP_REMINDER_OFF = -1L
        const val LAST_BACKUP_AT = "last_backup_at"
        const val LAST_SEEN_VERSION = "last_seen_version_code"
        const val APP_LOCK = "app_lock_enabled"
        const val KEEP_SCREEN_ON_WHILE_FEEDING = "keep_screen_on_while_feeding"
        const val ANIMATIONS = "animations_enabled"
        const val SHOW_BABY_NAME = "show_baby_name_on_lock_screen"
        const val SECURE_SCREEN = "secure_screen_enabled"
        const val FIRST_USE_AT = "first_use_at"
        const val BACKUP_TIP_DISMISSED = "backup_tip_dismissed"
        const val START_PAGE = "start_page"
        const val CARE_COUNTRY = "care_country"
        const val ACTIVE_BABY_ID = "active_baby_id"
    }
}
