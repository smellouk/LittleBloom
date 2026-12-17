package io.github.smellouk.littlebloom.feature.legal

import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.core.model.LegalDocument
import org.junit.Test

class LegalScreenshotTest : LbScreenshotTest() {
    private fun reader(
        document: LegalDocument,
        comfortable: Boolean = false,
    ) = LegalDocumentUiState(
        document = document,
        language = ScreenshotFixtures.language,
        text = ScreenshotFixtures.legalText(document),
        isLoading = false,
        comfortableReading = comfortable,
    )

    @Test
    fun reader_disclaimer() =
        captureThemed("legal/reader_disclaimer", padding = 0) {
            LegalDocumentScreen(
                reader(LegalDocument.DISCLAIMER),
                onAction = {},
                onBack = {},
                onEmergency = {},
                onLink = {},
            )
        }

    @Test
    fun reader_privacy() =
        captureThemed("legal/reader_privacy", padding = 0) {
            LegalDocumentScreen(
                reader(LegalDocument.PRIVACY),
                onAction = {},
                onBack = {},
                onEmergency = {},
                onLink = {},
            )
        }

    @Test
    fun reader_englishFallback() =
        captureThemed("legal/reader_fallback", padding = 0) {
            val text =
                ScreenshotFixtures
                    .legalText(
                        LegalDocument.TERMS,
                        AppLanguage.EN,
                    ).copy(requestedLanguage = AppLanguage.DE)
            LegalDocumentScreen(
                LegalDocumentUiState(LegalDocument.TERMS, AppLanguage.DE, text = text, isLoading = false),
                onAction = {},
                onBack = {},
                onEmergency = {},
                onLink = {},
            )
        }

    @Test
    fun reader_loadFailed() =
        captureThemed("legal/reader_load_failed", padding = 0) {
            LegalDocumentScreen(
                LegalDocumentUiState(
                    LegalDocument.TERMS,
                    ScreenshotFixtures.language,
                    isLoading = false,
                    loadFailed = true,
                ),
                onAction = {},
                onBack = {},
                onEmergency = {},
                onLink = {},
            )
        }

    private fun reaccept(
        name: String,
        vararg documents: LegalDocument,
        notNow: Boolean = false,
    ) = captureThemed("legal/$name", padding = 0) {
        ReacceptanceScreen(
            state =
                ReacceptanceUiState(
                    documents = documents.map { ChangedDocument(it, 2, ScreenshotFixtures.legalText(it).changes) },
                    showAcceptToContinue = notNow,
                ),
            onAction = {},
            onReadDocument = {},
            onRecordFeeding = {},
            onCloseApp = {},
            onEmergency = {},
            canCloseApp = !notNow,
        )
    }

    @Test
    fun reaccept_privacyOnly() = reaccept("reaccept_privacy", LegalDocument.PRIVACY)

    @Test
    fun reaccept_disclaimerAndTerms() =
        reaccept(
            "reaccept_disclaimer_terms",
            LegalDocument.DISCLAIMER,
            LegalDocument.TERMS,
        )

    @Test
    fun reaccept_iosNotNow() = reaccept("reaccept_ios_not_now", LegalDocument.TERMS, notNow = true)
}
