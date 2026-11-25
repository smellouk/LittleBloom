package io.github.smellouk.littlebloom.feature.legal

import androidx.compose.runtime.Composable
import io.github.smellouk.littlebloom.core.designsystem.component.LbConfirmDialog
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.common_cancel
import io.github.smellouk.littlebloom.resources.legal_external_link_open
import io.github.smellouk.littlebloom.resources.legal_external_link_text
import io.github.smellouk.littlebloom.resources.legal_external_link_title
import org.jetbrains.compose.resources.stringResource

/** What a link inside a bundled document points to. */
sealed interface DocumentLink {
    /** A relative link to another bundled legal document (`disclaimer.md`). */
    data class Document(
        val document: LegalDocument,
    ) : DocumentLink

    /** An `https` link, opened in the browser after confirmation. */
    data class External(
        val url: String,
    ) : DocumentLink

    data object Unsupported : DocumentLink

    companion object {
        fun parse(uri: String): DocumentLink {
            val trimmed = uri.trim()
            val file = trimmed.substringAfterLast('/').substringBefore('#').lowercase()
            if (!trimmed.contains("://") && file.endsWith(".md")) {
                val name = file.removeSuffix(".md")
                return LegalDocument.entries.firstOrNull { it.name.lowercase() == name }?.let(::Document) ?: Unsupported
            }
            return if (trimmed.startsWith("https://")) External(trimmed) else Unsupported
        }
    }
}

/** Host shown in the "Opens … in your browser" confirmation. */
fun hostOf(url: String): String = url.substringAfter("://").substringBefore('/').removePrefix("www.")

/**
 * Confirmation before leaving the offline app for the browser (SCREENS.md §15, §16): the app
 * itself makes no network calls, the browser does.
 */
@Composable
fun ExternalLinkDialog(
    url: String,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    LbConfirmDialog(
        title = stringResource(Res.string.legal_external_link_title),
        text = stringResource(Res.string.legal_external_link_text, hostOf(url)),
        confirmLabel = stringResource(Res.string.legal_external_link_open),
        dismissLabel = stringResource(Res.string.common_cancel),
        onConfirm = onOpen,
        onDismiss = onDismiss,
    )
}
