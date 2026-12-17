package io.github.smellouk.littlebloom.feature.legal

import io.github.smellouk.littlebloom.core.domain.platform.NotificationPermissionRequester
import io.github.smellouk.littlebloom.core.domain.platform.ScreenSecurity
import io.github.smellouk.littlebloom.core.model.LegalDocument

/** In-memory bundled files keyed by path. */
class FakeBundledContent(
    val files: MutableMap<String, String> = mutableMapOf(),
    val designSystemFiles: MutableMap<String, String> = mutableMapOf(),
) : BundledContent {
    override suspend fun read(path: String): String? = files[path]

    override suspend fun readDesignSystem(path: String): String? = designSystemFiles[path]

    companion object {
        /** All three documents in EN and DE (version [version]). */
        fun withLegalTexts(version: Int = 1): FakeBundledContent =
            FakeBundledContent(
                LegalDocument.entries
                    .flatMap { doc ->
                        AppLanguage.entries.map { lang ->
                            LegalMarkdown.path(doc, lang) to
                                sampleLegalText(doc, lang, version)
                        }
                    }.toMap()
                    .toMutableMap(),
            )

        fun sampleLegalText(
            document: LegalDocument,
            language: AppLanguage,
            version: Int = 1,
        ): String =
            """
            |---
            |version: $version
            |updated: 2026-11-25
            |changes: ${document.name} ${language.tag} v$version changes
            |---
            |
            |# ${document.name} ${language.tag}
            |
            |**Intro** text.
            |
            |- point one
            |
            |## ${if (language == AppLanguage.DE) "Im Notfall" else "In an emergency"}
            |
            |Call **📞 112** now.
            |
            """.trimMargin()
    }
}

class FixedLanguageProvider(
    var language: AppLanguage = AppLanguage.EN,
) : AppLanguageProvider {
    override fun current(): AppLanguage = language
}

class FakeNotificationPermissionRequester(
    var granted: Boolean = false,
    /** What the user answers to the prompt. */
    var answer: Boolean = true,
) : NotificationPermissionRequester {
    var requestCount: Int = 0
        private set

    override suspend fun isGranted(): Boolean = granted

    override suspend fun request(): Boolean {
        requestCount++
        granted = answer
        return answer
    }
}

class FakeScreenSecurity : ScreenSecurity {
    var secure: Boolean? = null
        private set

    override fun setSecure(enabled: Boolean) {
        secure = enabled
    }
}
