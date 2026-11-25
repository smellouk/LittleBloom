package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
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
    NavigationBar(modifier = modifier, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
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
                    // Five labels share the width: rather than break a word ("Feedi/ng") at large
                    // font scales, a label that doesn't fit on one line steps its size down.
                    Text(
                        item.label,
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        autoSize =
                            TextAutoSize.StepBased(
                                minFontSize = MIN_NAV_LABEL_SIZE,
                                maxFontSize = MaterialTheme.typography.labelMedium.fontSize,
                            ),
                    )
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

private val MIN_NAV_LABEL_SIZE = 7.sp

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
