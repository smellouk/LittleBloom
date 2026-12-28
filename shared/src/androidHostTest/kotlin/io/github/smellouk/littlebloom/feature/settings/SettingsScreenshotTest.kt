package io.github.smellouk.littlebloom.feature.settings

import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.core.model.MeasurementSystem
import io.github.smellouk.littlebloom.core.model.StartPage
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.testing.aBaby
import io.github.smellouk.littlebloom.feature.legal.ScreenshotFixtures
import kotlinx.datetime.LocalDate
import org.junit.Test

class SettingsScreenshotTest : LbScreenshotTest() {
    private fun settings(hasCrashReporting: Boolean) =
        SettingsUiState(
            baby = aBaby(name = "Mila", birthDate = LocalDate(2026, 10, 20)),
            themeMode = ThemeMode.SYSTEM,
            hasCrashReporting = hasCrashReporting,
            secureScreenEnabled = true,
            reminderSummary = ReminderSummary.ON,
            versionName = "0.1.0",
            versionCode = 100,
            flavor = if (hasCrashReporting) "play" else "foss",
            language = ScreenshotFixtures.language,
        )

    @Test
    fun privacy_namesHidden() =
        captureThemed("settings/privacy_names_hidden", fontScales = listOf(1f, 2f)) {
            BabyNamePrivacySetting(showName = false, onCheckedChange = {})
        }

    @Test
    fun settings_play() =
        captureThemed("settings/settings_play", padding = 0) {
            SettingsScreen(settings(hasCrashReporting = true), onAction = {}, navigation = SettingsNavigation())
        }

    @Test
    fun settings_foss() =
        captureThemed("settings/settings_foss", padding = 0) {
            SettingsScreen(
                settings(hasCrashReporting = false).copy(baby = null, reminderSummary = ReminderSummary.NOT_SET_UP),
                onAction = {},
                navigation = SettingsNavigation(),
            )
        }

    @Test
    fun themeDialog() =
        captureThemed("settings/theme_dialog") {
            ThemeDialogContent(selected = ThemeMode.SYSTEM, onSelect = {}, onDismiss = {})
        }

    @Test
    fun settings_startPageFeeding() =
        captureThemed("settings/settings_start_page", padding = 0, fontScales = listOf(1f, 2f)) {
            SettingsScreen(
                settings(hasCrashReporting = false).copy(startPage = StartPage.FEEDING),
                onAction = {},
                navigation = SettingsNavigation(),
            )
        }

    @Test
    fun measurementUnitsDialog() =
        captureThemed("settings/measurement_units_dialog", fontScales = listOf(1f, 2f)) {
            MeasurementUnitDialogContent(MeasurementSystem.US, onSelect = {}, onDismiss = {})
        }

    @Test
    fun startPageDialog() =
        captureThemed("settings/start_page_dialog") {
            StartPageDialogContent(selected = StartPage.HOME, onSelect = {}, onDismiss = {})
        }

    @Test
    fun deleteDialog() =
        captureThemed("settings/delete_dialog") {
            DeleteAllDialogContent(
                isDeleting = false,
                failed = false,
                onBackUpFirst = {},
                onConfirm = {},
                onDismiss = {},
            )
        }

    @Test
    fun deleteDialog_failed() =
        captureThemed("settings/delete_dialog_failed") {
            DeleteAllDialogContent(
                isDeleting = false,
                failed = true,
                onBackUpFirst = {},
                onConfirm = {},
                onDismiss = {},
            )
        }

    @Test
    fun babyProfile() =
        captureThemed("settings/baby_profile", padding = 0) {
            BabyProfileScreen(
                BabyProfileUiState(
                    form =
                        BabyProfileFormState(
                            name = "Mila",
                            birthDate = LocalDate(2026, 10, 20),
                            weight = "3,4",
                            length = "51",
                        ),
                    today = LocalDate(2026, 11, 25),
                    language = ScreenshotFixtures.language,
                    isLoading = false,
                ),
                onAction = {},
                onBack = {},
                onEmergency = {},
            )
        }
}
