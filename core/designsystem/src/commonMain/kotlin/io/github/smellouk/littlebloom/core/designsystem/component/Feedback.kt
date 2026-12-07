package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.resources.Res
import io.github.smellouk.littlebloom.core.designsystem.resources.lb_loading
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Empty state (DESIGN_SYSTEM.md §8.9): centred column, max width 320: optional decorative
 * illustration (≤ 120 dp, drawn in its own colours in the variant for the current app theme,
 * including a dim warm one in Night; hidden from screen readers), `titleMedium` line, `bodyLarge` sentence, one primary button. Inviting, never guilt-inducing.
 */
@Composable
public fun LbEmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    illustration: LbIllustration? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth().padding(vertical = LbSpacing.s3),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = LittleBloomTheme.cardElevation,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = LbSpacing.s4), contentAlignment = Alignment.Center) {
            Column(
                Modifier.widthIn(max = 320.dp).padding(vertical = LbSpacing.s6),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(LbSpacing.s3),
            ) {
                if (illustration != null && !lbIsLargeFontScale()) {
                    LbIllustrationImage(illustration, Modifier.size(width = 96.dp, height = 72.dp))
                }
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (actionLabel != null && onAction != null) {
                    LbPrimaryButton(actionLabel, onClick = onAction, modifier = Modifier.padding(top = LbSpacing.s2))
                }
            }
        }
    }
}

/**
 * Dialog surface (DESIGN_SYSTEM.md §8.11): `surfaceContainerHigh`, `extraLarge` shape, title
 * `headlineSmall`, body `bodyLarge`. Dismiss on the left, confirm (written as the action) on the
 * right; the buttons stack when they don't fit side by side. A destructive confirm uses `error`
 * *text* colour, never a filled red.
 *
 * Use it through [LbConfirmDialog]; it is public so the content can be screenshot-tested.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun LbDialogContent(
    title: String,
    text: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
) {
    val confirmColor = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier.widthIn(min = 280.dp, max = 560.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color =
            MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(LbSpacing.s6),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s4),
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(LbSpacing.s1),
            ) {
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = LbSizes.minTouchTarget)) {
                    Text(dismissLabel, style = MaterialTheme.typography.labelLarge)
                }
                TextButton(
                    onClick = onConfirm,
                    modifier = Modifier.heightIn(min = LbSizes.minTouchTarget),
                    colors = ButtonDefaults.textButtonColors(contentColor = confirmColor),
                ) {
                    Text(confirmLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/**
 * Confirmation dialog for irreversible or high-impact choices only (restore backup, delete an
 * attachment permanently, turn off reminders). Reversible actions use [LbUndoSnackbar] instead.
 * The platform dialog scrim is used (black; ~60 % in Night by the platform window).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun LbConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    BasicAlertDialog(onDismissRequest = onDismiss) {
        LbDialogContent(title, text, confirmLabel, dismissLabel, onConfirm, onDismiss, destructive = destructive)
    }
}

/** Snackbars carrying Undo stay at least this long (DESIGN_SYSTEM.md §8.12). */
public const val LB_UNDO_SNACKBAR_MIN_MILLIS: Long = 10_000L

/**
 * Snackbar with one Undo action (DESIGN_SYSTEM.md §8.12): `inverseSurface` /
 * `inverseOnSurface`, action in `inversePrimary`, `small` shape. Message and action wrap.
 *
 * @param message "Feeding saved · 20 min".
 * @param undoLabel "Undo" / "Rückgängig".
 */
@Composable
public fun LbUndoSnackbar(
    message: String,
    undoLabel: String,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Snackbar(
        modifier = modifier.padding(LbSpacing.s2),
        shape = MaterialTheme.shapes.small,
        containerColor = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        actionContentColor = MaterialTheme.colorScheme.inversePrimary,
        action = {
            TextButton(
                onClick = onUndo,
                modifier = Modifier.heightIn(min = LbSizes.minTouchTarget),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.inversePrimary),
            ) {
                Text(undoLabel, style = MaterialTheme.typography.labelLarge)
            }
        },
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge)
    }
}

/**
 * `SnackbarHost` that renders every snackbar as [LbUndoSnackbar] (or a plain one without action).
 * Show with `SnackbarDuration.Indefinite` and dismiss after the platform's accessibility timeout
 * (never shorter than [LB_UNDO_SNACKBAR_MIN_MILLIS]).
 */
@Composable
public fun LbSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(hostState, modifier) { data: SnackbarData ->
        val action = data.visuals.actionLabel
        if (action != null) {
            LbUndoSnackbar(data.visuals.message, action, onUndo = data::performAction)
        } else {
            Snackbar(
                modifier = Modifier.padding(LbSpacing.s2),
                shape = MaterialTheme.shapes.small,
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            ) { Text(data.visuals.message, style = MaterialTheme.typography.bodyLarge) }
        }
    }
}

@Preview
@Composable
private fun FeedbackPreview() {
    LbPreviewThemes {
        Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.cardGap)) {
            LbEmptyState(
                title = "No feedings recorded yet today.",
                body = "Start a feeding with the buttons below.",
                actionLabel = "Start feeding",
                onAction = {},
            )
            LbDialogContent(
                title = "Restore backup?",
                text = "This replaces all records on this phone.",
                confirmLabel = "Restore",
                dismissLabel = "Cancel",
                onConfirm = {},
                onDismiss = {},
                destructive = true,
            )
            LbUndoSnackbar("Feeding saved · 20 min", "Undo", onUndo = {})
        }
    }
}

/** A labelled, quiet loading state; local content must never leave a blank screen. */
@Composable
public fun LbLoadingState(modifier: Modifier = Modifier) {
    Text(
        stringResource(Res.string.lb_loading),
        modifier = modifier.fillMaxWidth().padding(LbSpacing.s4),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
