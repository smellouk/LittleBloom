package io.github.smellouk.littlebloom.feature.legal

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.github.smellouk.littlebloom.core.domain.legal.RequiredConsentsUseCase
import io.github.smellouk.littlebloom.core.model.LegalConsent
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.core.testing.FakeLegalConsentRepository
import io.github.smellouk.littlebloom.core.testing.FixtureNow
import io.github.smellouk.littlebloom.core.testing.TestClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

class LegalTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun parse_stripsFrontMatterAndH1() {
        val parsed =
            LegalMarkdown.parse(
                FakeBundledContent.sampleLegalText(LegalDocument.TERMS, AppLanguage.EN, version = 3),
            )

        assertThat(parsed.frontMatter["version"]).isEqualTo("3")
        assertThat(parsed.title).isEqualTo("TERMS en")
        assertThat(parsed.body.startsWith("**Intro**")).isTrue()
    }

    @Test
    fun parse_withoutFrontMatter_keepsEverythingAsBody() {
        val parsed = LegalMarkdown.parse("Just text\n\n## Heading")

        assertThat(parsed.frontMatter.isEmpty()).isTrue()
        assertThat(parsed.title).isNull()
        assertThat(parsed.body).isEqualTo("Just text\n\n## Heading")
    }

    @Test
    fun sections_splitAtH2_andFindEmergencySection() {
        val body =
            LegalMarkdown
                .parse(
                    FakeBundledContent.sampleLegalText(LegalDocument.DISCLAIMER, AppLanguage.DE),
                ).body

        val sections = LegalMarkdown.sections(body)
        assertThat(sections.map { it.heading }).containsExactly(null, "Im Notfall")
        val emergency = LegalMarkdown.emergencySection(body)
        assertThat(emergency).isNotNull()
        assertThat(LegalMarkdown.stripPhoneEmoji(emergency!!.markdown)).isEqualTo("Call **112** now.")
    }

    @Test
    fun unwrapSoftBreaks_joinsWrappedLinesButKeepsBlocks() {
        val markdown = "One\ntwo\n\n- item\n  continued\n- next\n\nEnd  \nhard"

        assertThat(LegalMarkdown.unwrapSoftBreaks(markdown))
            .isEqualTo("One two\n\n- item continued\n- next\n\nEnd  \nhard")
    }

    @Test
    fun loader_missingGerman_fallsBackToEnglish() =
        runTest {
            val content = FakeBundledContent.withLegalTexts()
            content.files.remove(LegalMarkdown.path(LegalDocument.PRIVACY, AppLanguage.DE))

            val text = LegalTextLoader(content).load(LegalDocument.PRIVACY, AppLanguage.DE)!!

            assertThat(text.language).isEqualTo(AppLanguage.EN)
            assertThat(text.isFallback).isTrue()
            assertThat(text.updated).isEqualTo(LocalDate(2026, 11, 25))
        }

    @Test
    fun loader_missingEverywhere_returnsNull() =
        runTest {
            assertThat(LegalTextLoader(FakeBundledContent()).load(LegalDocument.TERMS, AppLanguage.DE)).isNull()
        }

    @Test
    fun links_relativeMarkdownOpensDocument_httpsIsExternal() {
        assertThat(DocumentLink.parse("disclaimer.md")).isEqualTo(DocumentLink.Document(LegalDocument.DISCLAIMER))
        assertThat(DocumentLink.parse("./privacy.md#rights")).isEqualTo(DocumentLink.Document(LegalDocument.PRIVACY))
        assertThat(DocumentLink.parse("https://github.com/x")).isEqualTo(DocumentLink.External("https://github.com/x"))
        assertThat(DocumentLink.parse("http://insecure.example")).isEqualTo(DocumentLink.Unsupported)
        assertThat(DocumentLink.parse("SECURITY.md")).isEqualTo(DocumentLink.Unsupported)
        assertThat(hostOf("https://www.github.com/smellouk/littlebloom")).isEqualTo("github.com")
    }

    @Test
    fun formatDate_perLanguage() {
        val date = LocalDate(2026, 11, 5)
        assertThat(formatDate(date, AppLanguage.DE)).isEqualTo("05.11.2026")
        assertThat(formatDate(date, AppLanguage.EN)).isEqualTo("5 Nov 2026")
    }

    @Test
    fun documentViewModel_switchLanguage_reloads() =
        runTest {
            val vm =
                LegalDocumentViewModel(
                    LegalDocument.TERMS,
                    LegalTextLoader(FakeBundledContent.withLegalTexts()),
                    FixedLanguageProvider(),
                )
            assertThat(
                vm.state.value.text
                    ?.title,
            ).isEqualTo("TERMS en")

            vm.onAction(LegalDocumentAction.SwitchLanguage(AppLanguage.DE))
            assertThat(
                vm.state.value.text
                    ?.title,
            ).isEqualTo("TERMS de")

            vm.onAction(LegalDocumentAction.ToggleComfortableReading)
            assertThat(vm.state.value.comfortableReading).isTrue()
        }

    @Test
    fun documentViewModel_missingFile_reportsFailure() =
        runTest {
            val vm =
                LegalDocumentViewModel(
                    LegalDocument.TERMS,
                    LegalTextLoader(FakeBundledContent()),
                    FixedLanguageProvider(),
                )

            assertThat(vm.state.value.loadFailed).isTrue()
            assertThat(vm.state.value.isLoading).isFalse()
        }

    @Test
    fun reacceptance_listsOnlyOutdatedDocuments_andAcceptRecordsThem() =
        runTest {
            val consents =
                FakeLegalConsentRepository(
                    listOf(
                        LegalConsent(LegalDocument.DISCLAIMER, 2, FixtureNow),
                        LegalConsent(LegalDocument.TERMS, 1, FixtureNow),
                        LegalConsent(LegalDocument.PRIVACY, 1, FixtureNow),
                    ),
                )
            val bundled = mapOf(LegalDocument.DISCLAIMER to 2, LegalDocument.TERMS to 2, LegalDocument.PRIVACY to 1)
            val useCase = RequiredConsentsUseCase(bundled, consents, TestClock())
            val vm =
                ReacceptanceViewModel(
                    useCase,
                    LegalTextLoader(FakeBundledContent.withLegalTexts(version = 2)),
                    FixedLanguageProvider(),
                )

            assertThat(vm.state.value.documents)
                .containsExactly(ChangedDocument(LegalDocument.TERMS, 2, "TERMS en v2 changes"))

            vm.onAction(ReacceptanceAction.Accept)

            assertThat(
                consents.consents.value
                    .first { it.document == LegalDocument.TERMS }
                    .version,
            ).isEqualTo(2)
        }

    @Test
    fun reacceptance_privacyV1AcceptedAndV2Bundled_asksForPrivacyOnlyWithItsChanges() =
        runTest {
            val consents =
                FakeLegalConsentRepository(
                    LegalDocument.entries.map { LegalConsent(it, 1, FixtureNow) },
                )
            val bundled = mapOf(LegalDocument.DISCLAIMER to 1, LegalDocument.TERMS to 1, LegalDocument.PRIVACY to 2)
            val content = FakeBundledContent.withLegalTexts()
            content.files[LegalMarkdown.path(LegalDocument.PRIVACY, AppLanguage.DE)] =
                FakeBundledContent.sampleLegalText(LegalDocument.PRIVACY, AppLanguage.DE, version = 2)
            val vm =
                ReacceptanceViewModel(
                    RequiredConsentsUseCase(bundled, consents, TestClock()),
                    LegalTextLoader(content),
                    FixedLanguageProvider(AppLanguage.DE),
                )

            assertThat(vm.state.value.documents)
                .containsExactly(ChangedDocument(LegalDocument.PRIVACY, 2, "PRIVACY de v2 changes"))
        }

    @Test
    fun reacceptance_notNow_showsInfoWhereAppCantClose() =
        runTest {
            val useCase =
                RequiredConsentsUseCase(mapOf(LegalDocument.TERMS to 1), FakeLegalConsentRepository(), TestClock())
            val vm =
                ReacceptanceViewModel(
                    useCase,
                    LegalTextLoader(FakeBundledContent.withLegalTexts()),
                    FixedLanguageProvider(),
                )

            vm.onAction(ReacceptanceAction.NotNow)

            assertThat(vm.state.value.showAcceptToContinue).isTrue()
        }
}
