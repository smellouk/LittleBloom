package io.github.smellouk.littlebloom.core.data.settings

import app.cash.turbine.test
import com.russhwolf.settings.MapSettings
import io.github.smellouk.littlebloom.core.data.TestDispatchers
import io.github.smellouk.littlebloom.core.model.AppSettings
import io.github.smellouk.littlebloom.core.model.OnboardingStep
import io.github.smellouk.littlebloom.core.model.ThemeMode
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
    fun observeSettings_emptyStorage_emitsDefaults() =
        runTest {
            val repo = SettingsRepositoryImpl(storage, TestDispatchers(UnconfinedTestDispatcher(testScheduler)))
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
                    onboardingStep = OnboardingStep.DONE,
                    crashReportingEnabled = true,
                    backupReminderInterval = null,
                    lastBackupAt = Instant.parse("2026-01-15T10:00:00Z"),
                    lastSeenVersionCode = 100,
                    appLockEnabled = true,
                    secureScreenEnabled = true,
                    firstUseAt = Instant.parse("2026-01-01T08:00:00Z"),
                    backupTipDismissed = true,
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
    fun clear_resetsToDefaults() =
        runTest {
            val repo = SettingsRepositoryImpl(storage, TestDispatchers(UnconfinedTestDispatcher(testScheduler)))
            repo.update { it.copy(themeMode = ThemeMode.DARK) }
            repo.clear()
            repo.observeSettings().test { assertEquals(AppSettings(), awaitItem()) }
            assertEquals(emptySet(), storage.keys)
        }
}
