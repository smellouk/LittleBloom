package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons

/**
 * One bottom-navigation destination (DESIGN_SYSTEM.md §8.2).
 *
 * @param key stable id the caller uses to identify the destination.
 * @param label short nav label (always shown; may wrap to 2 lines): "Home" / "Start".
 * @param icon unselected icon.
 * @param selectedIcon selected icon (defaults to [icon]).
 * @param showDot small dot badge without a number (e.g. while a feeding timer runs).
 * @param dotDescription screen-reader text for the dot, e.g. "Timer running".
 * @param testTag optional test tag of the item (E2E tests).
 */
@Immutable
public data class LbNavItem<K>(
    val key: K,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
    val showDot: Boolean = false,
    val dotDescription: String? = null,
    val testTag: String? = null,
)

/** The app's 5 destinations in order, with their icons; labels come from the feature's strings. */
public object LbNavIcons {
    public val Home: ImageVector get() = LbIcons.Home
    public val Feeding: ImageVector get() = LbIcons.Feeding
    public val Symptoms: ImageVector get() = LbIcons.Symptom
    public val Growth: ImageVector get() = LbIcons.Growth
    public val Settings: ImageVector get() = LbIcons.Settings
}

/**
 * M3 `NavigationBar` on `surfaceContainer` with labels always visible; grows with the labels.
 */
@Composable
public fun <K> LbNavigationBar(
    items: List<LbNavItem<K>>,
    selectedKey: K,
    onSelect: (K) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Five labels share the width. Rather than break a word ("Feedi/ng") at large font scales,
    // every label uses the largest size at which the longest one fits on one line.
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val base = MaterialTheme.typography.labelMedium
    BoxWithConstraints(modifier) {
        val slotPx = with(density) { (maxWidth / items.size.coerceAtLeast(1) - NAV_LABEL_PADDING).toPx() }
        val widest = items.maxOfOrNull { measurer.measure(it.label, base, softWrap = false).size.width } ?: 0
        val shrink = if (widest > slotPx && widest > 0) slotPx / widest else 1f
        val labelStyle =
            if (shrink <
                1f
            ) {
                base.copy(fontSize = base.fontSize * shrink, lineHeight = base.lineHeight * shrink)
            } else {
                base
            }
        NavigationBarContent(items, selectedKey, onSelect, labelStyle)
    }
}

@Composable
private fun <K> NavigationBarContent(
    items: List<LbNavItem<K>>,
    selectedKey: K,
    onSelect: (K) -> Unit,
    labelStyle: TextStyle,
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        items.forEach { item ->
            val selected = item.key == selectedKey
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(item.key) },
                modifier = if (item.testTag != null) Modifier.testTag(item.testTag) else Modifier,
                alwaysShowLabel = true,
                icon = {
                    BadgedBox(badge = { if (item.showDot) Badge(containerColor = MaterialTheme.colorScheme.primary) }) {
                        Icon(
                            if (selected) item.selectedIcon else item.icon,
                            contentDescription = if (item.showDot) item.dotDescription else null,
                        )
                    }
                },
                label = {
                    Text(item.label, style = labelStyle, textAlign = TextAlign.Center, maxLines = 1)
                },
                colors =
                    NavigationBarItemDefaults.colors(
                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
            )
        }
    }
}

private val NAV_LABEL_PADDING = 8.dp

@Preview
@Composable
private fun NavigationPreview() {
    LbPreviewThemes {
        LbNavigationBar(
            items =
                listOf(
                    LbNavItem(0, "Home", LbNavIcons.Home),
                    LbNavItem(1, "Feeding", LbNavIcons.Feeding, showDot = true),
                    LbNavItem(2, "Symptoms", LbNavIcons.Symptoms),
                    LbNavItem(3, "Growth", LbNavIcons.Growth),
                    LbNavItem(4, "Settings", LbNavIcons.Settings),
                ),
            selectedKey = 0,
            onSelect = {},
        )
    }
}
