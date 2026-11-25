package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing

/**
 * Text styles for bundled Markdown documents (legal texts, What's new history, licences) —
 * DESIGN_SYSTEM.md §8.16. Feed these into the Markdown renderer's typography/colours.
 *
 * @property heading H2 (`titleLarge`); mark it as a heading in semantics.
 * @property subheading H3 (`titleMedium`).
 * @property body `bodyLarge` with 1.5× line height and automatic hyphenation (German compounds).
 * @property meta the front-matter line "Version 1 · updated 25.11.2026".
 * @property link inline links (`primary`).
 * @property paragraphSpacing space between blocks (16 dp).
 * @property maxWidth ≈ 70 characters per line.
 */
@Immutable
public data class LbLegalTextStyles(
    val heading: TextStyle,
    val subheading: TextStyle,
    val body: TextStyle,
    val meta: TextStyle,
    val link: Color,
    val paragraphSpacing: Dp,
    val maxWidth: Dp,
)

/** The [LbLegalTextStyles] for the current theme. */
@Composable
public fun lbLegalTextStyles(): LbLegalTextStyles {
    val t = MaterialTheme.typography
    val c = MaterialTheme.colorScheme
    return LbLegalTextStyles(
        heading = t.titleLarge.copy(color = c.onSurface),
        subheading = t.titleMedium.copy(color = c.onSurface),
        body = t.bodyLarge.copy(color = c.onSurface, lineHeight = 1.5.em, hyphens = Hyphens.Auto),
        meta = t.bodyMedium.copy(color = c.onSurfaceVariant),
        link = c.primary,
        paragraphSpacing = LbSpacing.s4,
        maxWidth = 640.dp,
    )
}

/**
 * Reading container for a bundled Markdown document: centred, max ≈ 70 characters per line,
 * optional meta line on top, blocks spaced by 16 dp. Put the rendered Markdown in [content];
 * wrap the disclaimer's emergency section in [LbEmergencyCallout].
 */
@Composable
public fun LbLegalDocumentContainer(
    modifier: Modifier = Modifier,
    meta: String? = null,
    content: @Composable () -> Unit,
) {
    val styles = lbLegalTextStyles()
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = styles.maxWidth).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(styles.paragraphSpacing),
        ) {
            if (meta != null) Text(meta, style = styles.meta)
            content()
        }
    }
}

@Preview
@Composable
private fun LegalPreview() {
    LbPreviewThemes {
        LbLegalDocumentContainer(meta = "Version 1 · updated 25.11.2026") {
            val s = lbLegalTextStyles()
            Text("1. What this app is", style = s.heading)
            Text(
                "Little Bloom helps you organise everyday care. It is additional support, not a medical app.",
                style = s.body,
            )
            LbEmergencyCallout { Text("In an emergency, call 112.", style = s.body.copy(color = Color.Unspecified)) }
        }
    }
}
