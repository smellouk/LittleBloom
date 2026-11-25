package io.github.smellouk.littlebloom.core.designsystem.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.theme.LbColorRole
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme

/**
 * Visual reference of the active theme: colour roles, semantic colours and the type scale.
 * Used by the theme-sampler screenshot test and previews; not shipped in a screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LbThemeSampler(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
        LbColorSampler()
        LbTypeSampler()
    }
}

/** Colour roles and semantic colours of the active theme. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LbColorSampler(modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val x = LittleBloomTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
        SamplerHeading("Material roles")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
        ) {
            Swatch("primary", c.primary, c.onPrimary)
            Swatch("primaryContainer", c.primaryContainer, c.onPrimaryContainer)
            Swatch("secondary", c.secondary, c.onSecondary)
            Swatch("secondaryContainer", c.secondaryContainer, c.onSecondaryContainer)
            Swatch("tertiary", c.tertiary, c.onTertiary)
            Swatch("tertiaryContainer", c.tertiaryContainer, c.onTertiaryContainer)
            Swatch("surface", c.surface, c.onSurface)
            Swatch("surfaceContainerLow", c.surfaceContainerLow, c.onSurface)
            Swatch("surfaceContainer", c.surfaceContainer, c.onSurface)
            Swatch("surfaceContainerHigh", c.surfaceContainerHigh, c.onSurfaceVariant)
            Swatch("surfaceContainerHighest", c.surfaceContainerHighest, c.onSurfaceVariant)
            Swatch("inverseSurface", c.inverseSurface, c.inversePrimary)
            Swatch("outline", c.outline, c.surface)
            Swatch("outlineVariant", c.outlineVariant, c.onSurface)
            Swatch("error", c.error, c.onError)
            Swatch("errorContainer", c.errorContainer, c.onErrorContainer)
        }
        SamplerHeading("Semantic colours")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
        ) {
            RoleSwatch("feeding", x.feeding)
            RoleSwatch("diaperWet", x.diaperWet)
            RoleSwatch("diaperDirty", x.diaperDirty)
            RoleSwatch("sleep", x.sleep)
            RoleSwatch("symptom", x.symptom)
            RoleSwatch("growth", x.growth)
            RoleSwatch("warning", x.warning)
            RoleSwatch("emergency", x.emergency)
            Swatch("emergency fill", x.emergency.accent, x.onEmergency)
        }
    }
}

/** The type scale of the active theme. */
@Composable
internal fun LbTypeSampler(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
        SamplerHeading("Type scale")
        val t = MaterialTheme.typography
        val lt = LittleBloomTheme.typography
        TypeSample("1:05:12", lt.timerDisplay)
        TypeSample("2 h 40 min", t.displayMedium)
        TypeSample("Willkommen", t.displaySmall)
        TypeSample("headlineMedium Stillen", t.headlineMedium)
        TypeSample("headlineSmall Notfall", t.headlineSmall)
        TypeSample("titleLarge Heute", t.titleLarge)
        TypeSample("statValue 9 h 20 min", lt.statValue)
        TypeSample("titleMedium Card title", t.titleMedium)
        TypeSample("titleSmall Sub-section", t.titleSmall)
        TypeSample("bodyLarge Größe, Übergänge, ẞ", t.bodyLarge)
        TypeSample("bodyMedium Meta line 14:30", t.bodyMedium)
        TypeSample("bodySmall Caption", t.bodySmall)
        TypeSample("labelLarge Button", t.labelLarge)
        TypeSample("labelMedium Chip", t.labelMedium)
        TypeSample("labelSmall Tick", t.labelSmall)
        TypeSample("tnum 1111:0000 / 8888", lt.timeLabel)
    }
}

@Composable
private fun SamplerHeading(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun Swatch(name: String, background: Color, content: Color) {
    Box(
        Modifier
            .widthIn(min = 120.dp)
            .background(background, MaterialTheme.shapes.small)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
            .padding(LbSpacing.s2),
    ) {
        Text(name, style = MaterialTheme.typography.labelMedium, color = content)
    }
}

@Composable
private fun RoleSwatch(name: String, role: LbColorRole) {
    Row(
        Modifier
            .widthIn(min = 120.dp)
            .background(role.container, MaterialTheme.shapes.small)
            .padding(LbSpacing.s2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
    ) {
        Box(Modifier.size(16.dp).background(role.accent, CircleShape))
        Text(name, style = MaterialTheme.typography.labelMedium, color = role.onContainer)
    }
}

@Composable
private fun TypeSample(text: String, style: TextStyle) {
    Text(text, style = style, color = MaterialTheme.colorScheme.onSurface)
}

@Preview
@Composable
private fun LbThemeSamplerPreview() {
    LittleBloomTheme { LbThemeSampler(Modifier.background(MaterialTheme.colorScheme.surface).padding(16.dp)) }
}
