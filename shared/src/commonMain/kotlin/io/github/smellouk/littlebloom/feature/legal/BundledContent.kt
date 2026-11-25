package io.github.smellouk.littlebloom.feature.legal

import androidx.compose.ui.text.intl.Locale
import io.github.smellouk.littlebloom.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi
import io.github.smellouk.littlebloom.core.designsystem.resources.Res as DesignSystemRes

/**
 * Files bundled in the app's Compose resources (legal texts, What's new, licences). An interface
 * so ViewModels stay testable without the resource system.
 */
interface BundledContent {
    /** Text of `composeResources/files/...` in `:shared`, or `null` if missing. */
    suspend fun read(path: String): String?

    /** Text of `composeResources/files/...` in `:core:designsystem` (font licences), or `null`. */
    suspend fun readDesignSystem(path: String): String?
}

@OptIn(ExperimentalResourceApi::class)
internal class ComposeResourcesBundledContent : BundledContent {
    override suspend fun read(path: String): String? = runCatching { Res.readBytes(path).decodeToString() }.getOrNull()

    override suspend fun readDesignSystem(path: String): String? =
        runCatching { DesignSystemRes.readBytes(path).decodeToString() }.getOrNull()
}

/** The two app languages; anything that isn't German falls back to English. */
enum class AppLanguage(
    val tag: String,
) {
    EN("en"),
    DE("de"),
    ;

    companion object {
        fun fromTag(tag: String): AppLanguage = if (tag.lowercase().startsWith("de")) DE else EN
    }
}

/** The language bundled content is shown in (follows the system locale, like string resources). */
fun interface AppLanguageProvider {
    fun current(): AppLanguage
}

internal class ComposeLocaleLanguageProvider : AppLanguageProvider {
    override fun current(): AppLanguage = AppLanguage.fromTag(Locale.current.language)
}
