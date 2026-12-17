package io.github.smellouk.littlebloom.feature.legal

import io.github.smellouk.littlebloom.core.model.LegalDocument
import kotlinx.datetime.LocalDate

/**
 * A bundled legal document, ready to render: front matter parsed into [version]/[updated], the H1
 * moved to [title], the rest kept as Markdown in [body].
 *
 * @param language the language actually loaded; differs from [requestedLanguage] when the
 *   requested translation is missing and English is shown instead.
 */
data class LegalText(
    val document: LegalDocument,
    val title: String,
    val body: String,
    val version: Int?,
    val updated: LocalDate?,
    val language: AppLanguage,
    /** The `changes:` front matter: what this version changed, shown on re-acceptance. */
    val changes: String? = null,
    val requestedLanguage: AppLanguage = language,
) {
    val isFallback: Boolean get() = language != requestedLanguage
}

/** A block of a Markdown document: the text before the first H2, or one H2 section. */
data class MarkdownSection(
    val heading: String?,
    val markdown: String,
)

/**
 * The disclaimer's emergency guidance as a list: [signs] word for word from docs/legal, [note]
 * the remaining Markdown (e.g. "Do not use this app to decide whether to seek help.").
 */
data class EmergencyGuidance(
    val signs: List<String>,
    val note: String?,
)

/** Small, dependency-free helpers for the bundled Markdown files (docs/legal, licences). */
object LegalMarkdown {
    /** H2 titles of the disclaimer's emergency section (EN, DE); rendered in an emergency box. */
    val EmergencySectionHeadings: Set<String> =
        setOf("In an emergency", "Im Notfall", "En cas d’urgence", "في حالة الطوارئ")

    private val frontMatterRegex = Regex("""\A---\s*\n(.*?)\n---\s*\n""", RegexOption.DOT_MATCHES_ALL)

    data class Parsed(
        val frontMatter: Map<String, String>,
        val title: String?,
        val body: String,
    )

    /** Splits off the `---` front matter and the first H1. Never throws; bad input stays as body. */
    fun parse(raw: String): Parsed {
        val normalized = raw.replace("\r\n", "\n")
        val match = frontMatterRegex.find(normalized)
        val frontMatter =
            match
                ?.groupValues
                ?.get(1)
                ?.lines()
                ?.mapNotNull { line ->
                    val index = line.indexOf(':')
                    if (index <= 0) null else line.substring(0, index).trim() to line.substring(index + 1).trim()
                }?.toMap()
                .orEmpty()
        val rest = if (match != null) normalized.substring(match.range.last + 1) else normalized
        val lines = rest.lines()
        val h1Index = lines.indexOfFirst { it.startsWith("# ") }
        val firstContent = lines.indexOfFirst { it.isNotBlank() }
        return if (h1Index >= 0 && h1Index == firstContent) {
            Parsed(
                frontMatter = frontMatter,
                title = lines[h1Index].removePrefix("# ").trim(),
                body = lines.drop(h1Index + 1).joinToString("\n").trim(),
            )
        } else {
            Parsed(frontMatter, null, rest.trim())
        }
    }

    /** Splits [body] at H2 headings. The first section has no heading if text precedes the first H2. */
    fun sections(body: String): List<MarkdownSection> {
        val result = mutableListOf<MarkdownSection>()
        var heading: String? = null
        val current = StringBuilder()

        fun flush() {
            val text = current.toString().trim()
            if (text.isNotEmpty() || heading != null) result += MarkdownSection(heading, text)
            current.clear()
        }
        body.lines().forEach { line ->
            if (line.startsWith("## ")) {
                flush()
                heading = line.removePrefix("## ").trim()
            } else {
                current.append(line).append('\n')
            }
        }
        flush()
        return result
    }

    /** The disclaimer's emergency section, if present. */
    fun emergencySection(body: String): MarkdownSection? =
        sections(body).firstOrNull {
            it.heading in
                EmergencySectionHeadings
        }

    private val boldRegex = Regex("""\*\*(.+?)\*\*""")
    private val paragraphBreak = Regex("""\n\s*\n""")

    /**
     * Splits the disclaimer's emergency section into the warning signs and the closing note, so
     * the Emergency screen can show them as a short list (SCREENS.md §12) without restating the
     * legal text: the signs are the bold phrases of the first paragraph, except the last one
     * ("immediately" / "sofort"). The paragraph with the number is dropped (the call button
     * shows it). Returns null if the section doesn't have that shape; callers then show the
     * section as written.
     */
    fun emergencyGuidance(section: MarkdownSection): EmergencyGuidance? {
        val paragraphs =
            unwrapSoftBreaks(section.markdown)
                .split(paragraphBreak)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        val first = paragraphs.firstOrNull() ?: return null
        val bold = boldRegex.findAll(first).map { it.groupValues[1].trim() }.toList()
        if (bold.size < MIN_BOLD_PHRASES) return null
        val note =
            paragraphs
                .drop(1)
                .filterNot { it.contains(EMERGENCY_NUMBER_TEXT) }
                .joinToString("\n\n")
                .ifBlank { null }
        return EmergencyGuidance(signs = bold.dropLast(1), note = note)
    }

    private const val MIN_BOLD_PHRASES = 2
    private const val EMERGENCY_NUMBER_TEXT = "112"

    private val blockStart = Regex("""^\s*([-*+]\s|\d+\.\s|#|>|\|)""")

    /**
     * Joins hard-wrapped lines of a paragraph or list item into one line. The source files wrap at
     * ~100 columns; rendering the line breaks as spaces would otherwise leave double spaces.
     */
    fun unwrapSoftBreaks(markdown: String): String {
        val out = mutableListOf<String>()
        markdown.lines().forEach { line ->
            val previous = out.lastOrNull()
            val continues =
                previous != null &&
                    previous.isNotBlank() &&
                    line.isNotBlank() &&
                    !blockStart.containsMatchIn(line) &&
                    !previous.endsWith("  ")
            if (continues) out[out.lastIndex] = previous.trimEnd() + " " + line.trim() else out += line
        }
        return out.joinToString("\n")
    }

    /** The phone emoji is replaced by the `call` icon when rendering (SCREENS.md §15). */
    fun stripPhoneEmoji(markdown: String): String = markdown.replace("📞 ", "").replace("📞", "")

    fun parseDate(value: String?): LocalDate? = value?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    fun path(
        document: LegalDocument,
        language: AppLanguage,
    ): String = "files/legal/${language.tag}/${document.name.lowercase()}.md"
}

/** Loads a legal document in the requested language, falling back to English. */
class LegalTextLoader(
    private val content: BundledContent,
) {
    suspend fun load(
        document: LegalDocument,
        language: AppLanguage,
    ): LegalText? {
        val requested = content.read(LegalMarkdown.path(document, language))
        val (raw, loaded) =
            when {
                requested != null -> requested to language
                language != AppLanguage.EN ->
                    (content.read(LegalMarkdown.path(document, AppLanguage.EN)) ?: return null) to AppLanguage.EN
                else -> return null
            }
        val parsed = LegalMarkdown.parse(raw)
        return LegalText(
            document = document,
            title = parsed.title ?: document.name,
            body = parsed.body,
            version = parsed.frontMatter["version"]?.toIntOrNull(),
            updated = LegalMarkdown.parseDate(parsed.frontMatter["updated"]),
            language = loaded,
            requestedLanguage = language,
            changes = parsed.frontMatter["changes"]?.ifBlank { null },
        )
    }
}
