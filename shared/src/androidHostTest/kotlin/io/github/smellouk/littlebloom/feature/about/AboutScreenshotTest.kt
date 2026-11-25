package io.github.smellouk.littlebloom.feature.about

import com.mikepenz.aboutlibraries.Libs
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.feature.legal.ScreenshotFixtures
import kotlinx.datetime.LocalDate
import org.junit.Test

class AboutScreenshotTest : LbScreenshotTest() {
    @Test
    fun aboutLegal() =
        captureThemed("about/about_legal", padding = 0) {
            AboutLegalScreen(
                AboutLegalUiState(
                    versionName = "0.1.0",
                    versionCode = 100,
                    flavor = "foss",
                    sourceCodeUrl = "https://github.com/smellouk/littlebloom",
                    language = ScreenshotFixtures.language,
                    acceptedOn = LocalDate(2026, 11, 25),
                    acceptedVersions = listOf(1, 1, 1),
                ),
                navigation = AboutLegalNavigation(),
            )
        }

    @Test
    fun whatsNewHistory() =
        captureThemed("about/whats_new", padding = 0) {
            val language = ScreenshotFixtures.language
            WhatsNewHistoryScreen(
                WhatsNewHistoryUiState(
                    entries = WhatsNewParser.parse(ScreenshotFixtures.sharedResource(WhatsNewParser.path(language))),
                    language = language,
                    isLoading = false,
                ),
                onBack = {},
                onEmergency = {},
            )
        }

    @Test
    fun licenses() =
        captureThemed("about/licenses", padding = 0) {
            val libs = Libs.Builder().withJson(ScreenshotFixtures.sharedResource(LIBRARIES_JSON_PATH)).build()
            LicensesScreen(LicensesUiState(libs = libs, isLoading = false), onBack = {}, onEmergency = {}, onAsset = {})
        }

    @Test
    fun licenseText() =
        captureThemed("about/license_text", padding = 0) {
            LicenseTextScreen(
                LicenseTextUiState(
                    BundledAsset.INTER,
                    text = ScreenshotFixtures.designSystemResource("files/licenses/OFL-Inter.txt"),
                    isLoading = false,
                ),
                onBack = {},
                onEmergency = {},
            )
        }
}
