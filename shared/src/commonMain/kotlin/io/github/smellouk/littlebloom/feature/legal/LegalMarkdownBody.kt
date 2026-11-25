package io.github.smellouk.littlebloom.feature.legal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownColor
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.markdownPadding
import com.mikepenz.markdown.model.rememberMarkdownState
import io.github.smellouk.littlebloom.core.designsystem.component.LbEmergencyCallout
import io.github.smellouk.littlebloom.core.designsystem.component.LbLegalDocumentContainer
import io.github.smellouk.littlebloom.core.designsystem.component.lbLegalTextStyles
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.legal_meta_version
import io.github.smellouk.littlebloom.resources.legal_meta_version_updated
import io.github.smellouk.littlebloom.resources.legal_only_english
import org.jetbrains.compose.resources.stringResource

/**
 * Renders a bundled legal document (SCREENS.md §15): meta line from the front matter, H2 headings
 * as `titleLarge` with heading semantics, body via the Markdown renderer with
 * [lbLegalTextStyles], and the disclaimer's emergency section inside an emergency box.
 *
 * @param onLink every link tap (relative `*.md`, `https`, …); the caller decides what to do.
 * @param comfortableReading larger line height (the reader's `Aa` toggle).
 */
@Composable
fun LegalMarkdownBody(
    text: LegalText,
    onLink: (String) -> Unit,
    modifier: Modifier = Modifier,
    showMeta: Boolean = true,
    comfortableReading: Boolean = false,
) {
    val styles = lbLegalTextStyles()
    val meta =
        if (!showMeta || text.version == null) {
            null
        } else if (text.updated != null) {
            stringResource(Res.string.legal_meta_version_updated, text.version, formatDate(text.updated, text.language))
        } else {
            stringResource(Res.string.legal_meta_version, text.version)
        }
    val uriHandler = remember(onLink) { LinkHandler(onLink) }
    CompositionLocalProvider(LocalUriHandler provides uriHandler) {
        LbLegalDocumentContainer(modifier = modifier, meta = meta) {
            if (text.isFallback) {
                Text(stringResource(Res.string.legal_only_english), style = styles.meta)
            }
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(styles.paragraphSpacing)) {
                    LegalMarkdown.sections(text.body).forEach { section ->
                        val isEmergency =
                            text.document == LegalDocument.DISCLAIMER &&
                                section.heading in LegalMarkdown.EmergencySectionHeadings
                        if (isEmergency) {
                            EmergencySection(section, comfortableReading)
                        } else {
                            if (section.heading != null) {
                                Text(
                                    section.heading,
                                    style = styles.heading,
                                    modifier = Modifier.semantics { heading() },
                                )
                            }
                            if (section.markdown.isNotBlank()) {
                                LbMarkdown(section.markdown, comfortableReading = comfortableReading)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The disclaimer's emergency section in an `emergencyContainer` box, `📞` replaced by the call icon. */
@Composable
fun EmergencySection(
    section: MarkdownSection,
    comfortableReading: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val styles = lbLegalTextStyles()
    LbEmergencyCallout(modifier) {
        val color = LocalContentColor.current
        if (section.heading != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
            ) {
                Icon(LbIcons.Call, contentDescription = null, modifier = Modifier.size(24.dp))
                Text(
                    section.heading,
                    style = styles.heading.copy(color = color),
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
        LbMarkdown(
            LegalMarkdown.stripPhoneEmoji(section.markdown),
            textColor = color,
            comfortableReading = comfortableReading,
        )
    }
}

/**
 * Markdown with the legal reading styles (DESIGN_SYSTEM.md §8.16). Parsed synchronously: the
 * files are small and bundled, and it keeps screenshots deterministic.
 */
@Composable
fun LbMarkdown(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = Color.Unspecified,
    comfortableReading: Boolean = false,
) {
    val styles = lbLegalTextStyles()
    val color = if (textColor.isSpecified) textColor else styles.body.color
    val body =
        styles.body.copy(
            color = color,
            lineHeight = if (comfortableReading) COMFORTABLE_LINE_HEIGHT.em else styles.body.lineHeight,
        )
    val heading = styles.heading.copy(color = color)
    val subheading = styles.subheading.copy(color = color)
    val typography =
        markdownTypography(
            h1 = heading,
            h2 = heading,
            h3 = subheading,
            h4 = subheading,
            h5 = subheading,
            h6 = subheading,
            text = body,
            paragraph = body,
            ordered = body,
            bullet = body,
            list = body,
            quote = body,
            table = body,
            textLink =
                TextLinkStyles(
                    style = SpanStyle(color = styles.link, textDecoration = TextDecoration.Underline),
                ),
        )
    val state = rememberMarkdownState(LegalMarkdown.unwrapSoftBreaks(markdown), immediate = true)
    Markdown(
        state,
        colors = markdownColor(text = color),
        typography = typography,
        modifier = modifier,
        padding = markdownPadding(block = LbSpacing.s2, listItemBottom = LbSpacing.s2),
    )
}

private class LinkHandler(
    private val onLink: (String) -> Unit,
) : UriHandler {
    override fun openUri(uri: String) = onLink(uri)
}

private const val COMFORTABLE_LINE_HEIGHT = 1.7f
