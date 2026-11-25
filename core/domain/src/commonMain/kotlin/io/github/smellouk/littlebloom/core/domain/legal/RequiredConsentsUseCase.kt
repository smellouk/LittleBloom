package io.github.smellouk.littlebloom.core.domain.legal

import io.github.smellouk.littlebloom.core.domain.repository.LegalConsentRepository
import io.github.smellouk.littlebloom.core.model.LegalConsent
import io.github.smellouk.littlebloom.core.model.LegalDocument
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/**
 * Compares accepted consents with the versions bundled in the app (front matter of
 * the legal Markdown files in docs/legal). A document needs (re)acceptance when it was never accepted or only an
 * older version was.
 */
public class RequiredConsentsUseCase(
    private val bundledVersions: Map<LegalDocument, Int>,
    private val repository: LegalConsentRepository,
    private val clock: Clock,
) {
    /** Documents that still need acceptance, in [LegalDocument] order. Empty = all accepted. */
    public operator fun invoke(): Flow<List<LegalDocument>> =
        repository
            .observeConsents()
            .map { required(bundledVersions, it) }
            .distinctUntilChanged()

    /** Records acceptance of the bundled version of [documents]. */
    public suspend fun accept(documents: Collection<LegalDocument>) {
        val now = clock.now()
        documents.forEach { document ->
            val version = bundledVersions[document] ?: return@forEach
            repository.accept(LegalConsent(document, version, now))
        }
    }

    public companion object {
        public fun required(
            bundledVersions: Map<LegalDocument, Int>,
            consents: List<LegalConsent>,
        ): List<LegalDocument> {
            val accepted = consents.groupBy { it.document }.mapValues { (_, list) -> list.maxOf { it.version } }
            return LegalDocument.entries.filter { document ->
                val bundled = bundledVersions[document] ?: return@filter false
                val acceptedVersion = accepted[document]
                acceptedVersion == null || acceptedVersion < bundled
            }
        }
    }
}
