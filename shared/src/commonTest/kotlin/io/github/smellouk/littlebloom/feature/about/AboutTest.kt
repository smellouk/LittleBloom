package io.github.smellouk.littlebloom.feature.about

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import io.github.smellouk.littlebloom.core.domain.common.BuildInfo
import io.github.smellouk.littlebloom.core.model.LegalConsent
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.core.testing.FakeLegalConsentRepository
import io.github.smellouk.littlebloom.core.testing.FixtureNow
import io.github.smellouk.littlebloom.core.testing.TestTimeZoneProvider
import io.github.smellouk.littlebloom.feature.legal.AppLanguage
import io.github.smellouk.littlebloom.feature.legal.FakeBundledContent
import io.github.smellouk.littlebloom.feature.legal.FixedLanguageProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class AboutTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val json =
        """
        [
          {"versionCode": 100, "versionName": "0.1.0", "date": "2026-11-25", "items": ["First"]},
          {"versionCode": 120, "versionName": "1.2.0", "date": "2026-12-24", "items": ["Second", "Third"], "extra": 1}
        ]
        """.trimIndent()

    @Test
    fun whatsNewParser_sortsNewestFirstAndIgnoresUnknownKeys() {
        val entries = WhatsNewParser.parse(json)

        assertThat(entries.map { it.versionName }).containsExactly("1.2.0", "0.1.0")
    }

    @Test
    fun whatsNewParser_malformed_returnsEmpty() {
        assertThat(WhatsNewParser.parse("{ not json")).isEmpty()
    }

    @Test
    fun whatsNewHistory_missingGerman_fallsBackToEnglish() =
        runTest {
            val content = FakeBundledContent(mutableMapOf(WhatsNewParser.path(AppLanguage.EN) to json))

            val vm = WhatsNewHistoryViewModel(content, FixedLanguageProvider(AppLanguage.DE))

            assertThat(vm.state.value.entries.size).isEqualTo(2)
        }

    @Test
    fun aboutLegal_showsLatestAcceptanceAndVersions() =
        runTest {
            val consents =
                FakeLegalConsentRepository(
                    listOf(
                        LegalConsent(LegalDocument.DISCLAIMER, 2, FixtureNow),
                        LegalConsent(LegalDocument.TERMS, 1, FixtureNow),
                    ),
                )
            val vm =
                AboutLegalViewModel(
                    BuildInfo("0.1.0", 100, "foss", false, isDebug = false, platform = BuildInfo.Platform.ANDROID),
                    consents,
                    TestTimeZoneProvider(),
                    FixedLanguageProvider(),
                )

            vm.state.test {
                val state = expectMostRecentItem()
                assertThat(state.acceptedOn).isEqualTo(LocalDate(2026, 1, 15))
                assertThat(state.acceptedVersions).containsExactly(2, 1, null)
                assertThat(state.issuesUrl).isEqualTo("https://github.com/smellouk/littlebloom/issues")
            }
        }
}
