package io.github.smellouk.littlebloom.core.data.settings

import app.cash.turbine.test
import com.russhwolf.settings.MapSettings
import io.github.smellouk.littlebloom.core.data.TestDispatchers
import io.github.smellouk.littlebloom.core.model.AppSettings
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.MeasurementSystem
import io.github.smellouk.littlebloom.core.model.OnboardingStep
import io.github.smellouk.littlebloom.core.model.RecordId
import io.github.smellouk.littlebloom.core.model.StartPage
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.model.VisualDesign
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class SettingsRepositoryImplTest {
    private val storage = MapSettings()

    @Test
    fun babyThemes_surviveRestartAndKeepLegacyDefaultsForOtherBabies() =
        runTest {
            val dispatchers = TestDispatchers(UnconfinedTestDispatcher(testScheduler))
            storage.putString("theme_mode", ThemeMode.DARK.name)
            val repo = SettingsRepositoryImpl(storage, dispatchers)
            val first = RecordId("mila")
            val second = RecordId("leo")
            val pearl = BabyTheme(VisualDesign.PEARL_POOL, ThemeMode.NIGHT)
            val before = repo.observeSettings().value.themeFor(second)
            repo.update { it.withBabyTheme(first, pearl) }
            val read = SettingsRepositoryImpl(storage, dispatchers).observeSettings().value
            assertEquals(pearl, read.themeFor(first))
            assertEquals(before, read.themeFor(second))
        }

    @Test
    fun observeSettings_emptyStorage_emitsDefaults() =
        runTest {
            val repo = SettingsRepositoryImpl(storage, TestDispatchers(UnconfinedTestDispatcher(testScheduler)))
            assertEquals(true, repo.currentSettings.showBabyNameOnLockScreen)
            repo.observeSettings().test { assertEquals(AppSettings(), awaitItem()) }
        }

    @Test
    fun update_persistsAndEmitsAndSurvivesRecreation() =
        runTest {
            val dispatchers = TestDispatchers(UnconfinedTestDispatcher(testScheduler))
            val repo = SettingsRepositoryImpl(storage, dispatchers)
            val changed =
                AppSettings(
                    themeMode = ThemeMode.NIGHT,
                    visualDesign = VisualDesign.PEARL_POOL,
                    onboardingStep = OnboardingStep.DONE,
                    crashReportingEnabled = true,
                    backupReminderInterval = null,
                    lastBackupAt = Instant.parse("2026-01-15T10:00:00Z"),
                    lastSeenVersionCode = 100,
                    appLockEnabled = true,
                    secureScreenEnabled = true,
                    showBabyNameOnLockScreen = false,
                    keepScreenOnWhileFeeding = true,
                    animationsEnabled = false,
                    measurementSystem = MeasurementSystem.US,
                    firstUseAt = Instant.parse("2026-01-01T08:00:00Z"),
                    backupTipDismissed = true,
                    startPage = StartPage.FEEDING,
                )
            repo.observeSettings().test {
                assertEquals(AppSettings(), awaitItem())
                repo.update { changed }
                assertEquals(changed, awaitItem())
            }
            assertEquals(changed, SettingsRepositoryImpl(storage, dispatchers).observeSettings().first())

            repo.update { it.copy(backupReminderInterval = 14.days, lastBackupAt = null) }
            SettingsRepositoryImpl(storage, dispatchers).observeSettings().test {
                val reloaded = awaitItem()
                assertEquals(14.days, reloaded.backupReminderInterval)
                assertEquals(null, reloaded.lastBackupAt)
            }
        }

    @Test
    fun read_storedStepRemovedAfterProfile_resolvesToDone() =
        runTest {
            val dispatchers = TestDispatchers(UnconfinedTestDispatcher(testScheduler))
            listOf("NOTIFICATIONS", "CRASH_REPORTING", "BACKUP_TIP").forEach { legacy ->
                storage.putString("onboarding_step", legacy)

                val step = SettingsRepositoryImpl(storage, dispatchers).observeSettings().first().onboardingStep

                assertEquals(OnboardingStep.DONE, step, legacy)
            }
        }

    @Test
    fun read_storedStepStillInFlow_isKept() =
        runTest {
            val dispatchers = TestDispatchers(UnconfinedTestDispatcher(testScheduler))
            OnboardingStep.entries.forEach { current ->
                storage.putString("onboarding_step", current.name)

                assertEquals(
                    current,
                    SettingsRepositoryImpl(storage, dispatchers).observeSettings().first().onboardingStep,
                )
            }
        }

    @Test
    fun read_unknownStoredStep_startsAtWelcome() =
        runTest {
            storage.putString("onboarding_step", "SOMETHING_ELSE")
            val repo = SettingsRepositoryImpl(storage, TestDispatchers(UnconfinedTestDispatcher(testScheduler)))

            assertEquals(OnboardingStep.WELCOME, repo.observeSettings().first().onboardingStep)
        }

    @Test
    fun read_unknownDesign_keepsNightAndDefaultsToOtterTide() =
        runTest {
            storage.putString("visual_design", "FUTURE_STYLE")
            storage.putString("theme_mode", "NIGHT")
            val settings =
                SettingsRepositoryImpl(storage, TestDispatchers(UnconfinedTestDispatcher(testScheduler)))
                    .observeSettings()
                    .value
            assertEquals(ThemeMode.NIGHT, settings.themeMode)
            assertEquals(VisualDesign.OTTER_TIDE, settings.visualDesign)
        }

    @Test
    fun read_startPage_missingOrUnknown_defaultsToHome() =
        runTest {
            val repo = SettingsRepositoryImpl(storage, TestDispatchers(UnconfinedTestDispatcher(testScheduler)))
            assertEquals(StartPage.HOME, repo.observeSettings().first().startPage)

            storage.putString("start_page", "LAST_USED")
            val reread = SettingsRepositoryImpl(storage, TestDispatchers(UnconfinedTestDispatcher(testScheduler)))
            assertEquals(StartPage.HOME, reread.observeSettings().first().startPage)
        }

    @Test
    fun clear_resetsToDefaults() =
        runTest {
            val repo = SettingsRepositoryImpl(storage, TestDispatchers(UnconfinedTestDispatcher(testScheduler)))
            repo.update { it.copy(themeMode = ThemeMode.DARK) }
            repo.clear()
            assertEquals(true, repo.currentSettings.showBabyNameOnLockScreen)
            repo.observeSettings().test { assertEquals(AppSettings(), awaitItem()) }
            assertEquals(emptySet(), storage.keys)
        }
}
