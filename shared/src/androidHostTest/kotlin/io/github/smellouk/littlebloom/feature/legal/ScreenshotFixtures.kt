package io.github.smellouk.littlebloom.feature.legal

import io.github.smellouk.littlebloom.core.model.LegalDocument
import java.io.File
import java.util.Locale

/** Fixtures for team A screenshots: the real bundled texts, read from the repository. */
object ScreenshotFixtures {
    /** The app language of the locale `captureThemed` is currently rendering. */
    val language: AppLanguage get() = AppLanguage.fromTag(Locale.getDefault().language)

    private fun repoFile(path: String): File =
        listOf(File(path), File("../$path")).firstOrNull { it.exists() } ?: error("Missing fixture $path")

    fun legalText(
        document: LegalDocument,
        language: AppLanguage = this.language,
    ): LegalText {
        val raw = repoFile("docs/legal/${language.tag}/${document.name.lowercase()}.md").readText()
        val parsed = LegalMarkdown.parse(raw)
        return LegalText(
            document = document,
            title = parsed.title ?: document.name,
            body = parsed.body,
            version = parsed.frontMatter["version"]?.toIntOrNull(),
            updated = LegalMarkdown.parseDate(parsed.frontMatter["updated"]),
            language = language,
            changes = parsed.frontMatter["changes"],
        )
    }

    fun sharedResource(path: String): String = repoFile("shared/src/commonMain/composeResources/$path").readText()

    fun designSystemResource(path: String): String =
        repoFile(
            "core/designsystem/src/commonMain/composeResources/$path",
        ).readText()
}
