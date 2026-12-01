package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    public val Symptoms: ImageVector get() = LbIcons.Observation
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
    val large = LocalDensity.current.fontScale >= 1.5f
    Surface(modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                items.forEach { item ->
                    val selected = item.key == selectedKey
                    Column(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(item.key) })
                            .then(if (item.testTag != null) Modifier.testTag(item.testTag) else Modifier)
                            .semantics(mergeDescendants = true) {
                                contentDescription =
                                    listOfNotNull(
                                        item.label,
                                        item.dotDescription.takeIf { item.showDot },
                                    ).joinToString(", ")
                            }.padding(vertical = 8.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        BadgedBox(
                            badge = { if (item.showDot) Badge(containerColor = MaterialTheme.colorScheme.primary) },
                        ) {
                            Icon(
                                if (selected) item.selectedIcon else item.icon,
                                contentDescription = null,
                                tint =
                                    if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        if (!large) {
                            Text(
                                item.label,
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.Center,
                                color =
                                    if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                modifier = Modifier.clearAndSetSemantics {},
                            )
                        }
                    }
                }
            }
            // At large text the selected destination gets the full width; icon targets and spoken
            // labels remain available for all five tabs. Text is never reduced to fit a slot.
            if (large) {
                items.firstOrNull { it.key == selectedKey }?.let {
                    Text(
                        it.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp).clearAndSetSemantics {},
                    )
                }
            }
        }
    }
}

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
