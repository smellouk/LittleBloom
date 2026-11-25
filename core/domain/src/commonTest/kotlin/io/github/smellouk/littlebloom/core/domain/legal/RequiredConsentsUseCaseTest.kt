package io.github.smellouk.littlebloom.core.domain.legal

import app.cash.turbine.test
import io.github.smellouk.littlebloom.core.model.LegalConsent
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.core.model.LegalDocument.DISCLAIMER
import io.github.smellouk.littlebloom.core.model.LegalDocument.PRIVACY
import io.github.smellouk.littlebloom.core.model.LegalDocument.TERMS
import io.github.smellouk.littlebloom.core.testing.FakeLegalConsentRepository
import io.github.smellouk.littlebloom.core.testing.TestClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class RequiredConsentsUseCaseTest {
    private val at = Instant.parse("2026-01-01T00:00:00Z")
    private val bundled = mapOf(DISCLAIMER to 1, TERMS to 2, PRIVACY to 1)

    private fun consent(
        document: LegalDocument,
        version: Int,
    ) = LegalConsent(document, version, at)

    @Test
    fun required_newInstall_allDocuments() {
        assertEquals(listOf(DISCLAIMER, TERMS, PRIVACY), RequiredConsentsUseCase.required(bundled, emptyList()))
    }

    @Test
    fun required_allCurrentAccepted_none() {
        val consents = listOf(consent(DISCLAIMER, 1), consent(TERMS, 2), consent(PRIVACY, 1))

        assertEquals(emptyList(), RequiredConsentsUseCase.required(bundled, consents))
    }

    @Test
    fun required_outdatedVersion_reAcceptOnlyThatDocument() {
        val consents = listOf(consent(DISCLAIMER, 1), consent(TERMS, 1), consent(PRIVACY, 1))

        assertEquals(listOf(TERMS), RequiredConsentsUseCase.required(bundled, consents))
    }

    @Test
    fun required_newerAcceptedThanBundled_notRequired() {
        val consents = listOf(consent(DISCLAIMER, 3), consent(TERMS, 2), consent(PRIVACY, 1))

        assertEquals(emptyList(), RequiredConsentsUseCase.required(bundled, consents))
    }

    @Test
    fun required_multipleConsentsForDocument_usesHighest() {
        val consents = listOf(consent(TERMS, 2), consent(TERMS, 1), consent(DISCLAIMER, 1), consent(PRIVACY, 1))

        assertEquals(emptyList(), RequiredConsentsUseCase.required(bundled, consents))
    }

    @Test
    fun required_documentNotBundled_ignored() {
        assertEquals(listOf(DISCLAIMER), RequiredConsentsUseCase.required(mapOf(DISCLAIMER to 1), emptyList()))
    }

    @Test
    fun invoke_acceptUpdatesFlow() =
        runTest {
            val repo =
                FakeLegalConsentRepository(listOf(consent(DISCLAIMER, 1), consent(TERMS, 1), consent(PRIVACY, 1)))
            val clock = TestClock()
            val useCase = RequiredConsentsUseCase(bundled, repo, clock)

            useCase().test {
                assertEquals(listOf(TERMS), awaitItem())
                useCase.accept(listOf(TERMS))
                assertEquals(emptyList(), awaitItem())
            }
            assertEquals(LegalConsent(TERMS, 2, clock.now()), repo.consents.first().single { it.document == TERMS })
        }
}
