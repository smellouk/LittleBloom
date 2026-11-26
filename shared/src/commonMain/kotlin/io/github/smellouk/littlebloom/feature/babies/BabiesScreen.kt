package io.github.smellouk.littlebloom.feature.babies

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.smellouk.littlebloom.core.designsystem.component.LbBabyAvatar
import io.github.smellouk.littlebloom.core.designsystem.component.LbSecondaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbSnackbarHost
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextField
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.feature.home.ageText
import io.github.smellouk.littlebloom.navigation.MainScreenScaffold
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.babies_add
import io.github.smellouk.littlebloom.resources.babies_archive
import io.github.smellouk.littlebloom.resources.babies_archived_done
import io.github.smellouk.littlebloom.resources.babies_archived_header
import io.github.smellouk.littlebloom.resources.babies_archived_hint
import io.github.smellouk.littlebloom.resources.babies_cancel
import io.github.smellouk.littlebloom.resources.babies_delete
import io.github.smellouk.littlebloom.resources.babies_delete_body
import io.github.smellouk.littlebloom.resources.babies_delete_confirm
import io.github.smellouk.littlebloom.resources.babies_delete_title
import io.github.smellouk.littlebloom.resources.babies_delete_type_name
import io.github.smellouk.littlebloom.resources.babies_deleted
import io.github.smellouk.littlebloom.resources.babies_edit
import io.github.smellouk.littlebloom.resources.babies_intro
import io.github.smellouk.littlebloom.resources.babies_last_active
import io.github.smellouk.littlebloom.resources.babies_more
import io.github.smellouk.littlebloom.resources.babies_move_down
import io.github.smellouk.littlebloom.resources.babies_move_up
import io.github.smellouk.littlebloom.resources.babies_switcher_showing
import io.github.smellouk.littlebloom.resources.babies_title
import io.github.smellouk.littlebloom.resources.babies_unarchive
import io.github.smellouk.littlebloom.testTagsAsResourceIds
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Test tags of Settings → Babies (Maestro). Rows are numbered from 1: shown babies, then archived. */
object BabiesTags {
    const val SCREEN = "babies_screen"
    const val ADD = BabySwitcherTags.ADD
    const val ARCHIVE = "babies_archive"
    const val UNARCHIVE = "babies_unarchive"
    const val DELETE = "babies_delete"
    const val DELETE_INPUT = "babies_delete_input"
    const val DELETE_CONFIRM = "babies_delete_confirm"

    fun row(position: Int): String = "babies_row_$position"

    fun menu(position: Int): String = "babies_menu_$position"
}

@Composable
internal fun BabiesDestination(
    onBack: () -> Unit,
    onEmergency: () -> Unit,
    onEdit: (String) -> Unit,
    onAdd: () -> Unit,
) {
    val viewModel = koinViewModel<BabiesViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    BabiesScreen(
        state = state,
        onAction = { action ->
            when (action) {
                BabiesAction.Back -> onBack()
                BabiesAction.OpenEmergency -> onEmergency()
                BabiesAction.Add -> onAdd()
                is BabiesAction.Edit -> onEdit(action.id)
                else -> viewModel.onAction(action)
            }
        },
    )
}

/**
 * Settings → Babies (SCREENS.md §10a). Tap a baby to edit; the ⋮ menu reorders, archives (hides
 * without deleting) or deletes. Deleting asks the parent to type the baby's name.
 */
@Composable
fun BabiesScreen(
    state: BabiesUiState,
    onAction: (BabiesAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            when (message) {
                BabiesMessage.LastActive -> getString(Res.string.babies_last_active)
                is BabiesMessage.Archived -> getString(Res.string.babies_archived_done, message.name)
                is BabiesMessage.Deleted -> getString(Res.string.babies_deleted, message.name)
            },
        )
        onAction(BabiesAction.DismissMessage)
    }
    MainScreenScaffold(
        title = stringResource(Res.string.babies_title),
        onEmergency = { onAction(BabiesAction.OpenEmergency) },
        onBack = { onAction(BabiesAction.Back) },
        modifier = modifier.testTag(BabiesTags.SCREEN).testTagsAsResourceIds(),
        snackbarHost = { LbSnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = LbSpacing.s6),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s1),
        ) {
            Text(
                stringResource(Res.string.babies_intro),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s2),
            )
            state.shown.forEachIndexed { index, baby ->
                BabyListRow(
                    baby = baby,
                    position = index + 1,
                    showing = baby.id == state.activeId && state.shown.size > 1,
                    onClick = { onAction(BabiesAction.Edit(baby.id)) },
                ) { close ->
                    MenuItem(Res.string.babies_edit) {
                        close()
                        onAction(BabiesAction.Edit(baby.id))
                    }
                    if (index > 0) {
                        MenuItem(Res.string.babies_move_up) {
                            close()
                            onAction(BabiesAction.MoveUp(baby.id))
                        }
                    }
                    if (index < state.shown.lastIndex) {
                        MenuItem(Res.string.babies_move_down) {
                            close()
                            onAction(BabiesAction.MoveDown(baby.id))
                        }
                    }
                    MenuItem(Res.string.babies_archive, Modifier.testTag(BabiesTags.ARCHIVE)) {
                        close()
                        onAction(BabiesAction.Archive(baby.id))
                    }
                    MenuItem(Res.string.babies_delete, Modifier.testTag(BabiesTags.DELETE), destructive = true) {
                        close()
                        onAction(BabiesAction.RequestDelete(baby.id))
                    }
                }
            }
            Box(Modifier.padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s3)) {
                LbSecondaryButton(
                    text = stringResource(Res.string.babies_add),
                    onClick = { onAction(BabiesAction.Add) },
                    icon = Icons.Rounded.Add,
                    modifier = Modifier.fillMaxWidth().testTag(BabiesTags.ADD),
                )
            }
            if (state.archived.isNotEmpty()) {
                Text(
                    stringResource(Res.string.babies_archived_header),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier =
                        Modifier
                            .padding(start = LbSpacing.s4, end = LbSpacing.s4, top = LbSpacing.s4)
                            .semantics { heading() },
                )
                Text(
                    stringResource(Res.string.babies_archived_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s1),
                )
                state.archived.forEachIndexed { index, baby ->
                    BabyListRow(
                        baby = baby,
                        position = state.shown.size + index + 1,
                        showing = false,
                        onClick = { onAction(BabiesAction.Edit(baby.id)) },
                    ) { close ->
                        MenuItem(Res.string.babies_unarchive, Modifier.testTag(BabiesTags.UNARCHIVE)) {
                            close()
                            onAction(BabiesAction.Unarchive(baby.id))
                        }
                        MenuItem(Res.string.babies_delete, Modifier.testTag(BabiesTags.DELETE), destructive = true) {
                            close()
                            onAction(BabiesAction.RequestDelete(baby.id))
                        }
                    }
                }
            }
        }
    }
    state.deleteTarget?.let { DeleteBabyDialog(state, it, onAction) }
}

@Composable
private fun BabyListRow(
    baby: BabyItemUi,
    position: Int,
    showing: Boolean,
    onClick: () -> Unit,
    menu: @Composable (close: () -> Unit) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .testTag(BabiesTags.row(position))
            .padding(start = LbSpacing.s4, end = LbSpacing.s1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = 64.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s4),
        ) {
            LbBabyAvatar(baby.initial, baby.color, size = 40.dp)
            Column(Modifier.weight(1f).padding(vertical = LbSpacing.s2)) {
                Text(
                    baby.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val details =
                    listOfNotNull(
                        baby.age?.let { ageText(it) },
                        if (showing) stringResource(Res.string.babies_switcher_showing) else null,
                    )
                if (details.isNotEmpty()) {
                    Text(
                        details.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Box {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.testTag(BabiesTags.menu(position))) {
                Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(Res.string.babies_more, baby.name))
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                modifier = Modifier.testTagsAsResourceIds(),
            ) {
                menu { menuOpen = false }
            }
        }
    }
}

@Composable
private fun MenuItem(
    label: org.jetbrains.compose.resources.StringResource,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Text(
                stringResource(label),
                color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
        },
        onClick = onClick,
        modifier = modifier,
    )
}

/** Strong confirmation: the consequences in full, and the name has to be typed. */
@Composable
private fun DeleteBabyDialog(
    state: BabiesUiState,
    target: BabyItemUi,
    onAction: (BabiesAction) -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!state.deleting) onAction(BabiesAction.CancelDelete) },
        modifier = Modifier.testTagsAsResourceIds(),
        title = { Text(stringResource(Res.string.babies_delete_title, target.name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
                Text(
                    stringResource(Res.string.babies_delete_body, target.name),
                    style = MaterialTheme.typography.bodyMedium,
                )
                LbTextField(
                    value = state.deleteConfirmation,
                    onValueChange = { onAction(BabiesAction.DeleteConfirmationChanged(it)) },
                    label = stringResource(Res.string.babies_delete_type_name, target.name),
                    modifier = Modifier.testTag(BabiesTags.DELETE_INPUT),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onAction(BabiesAction.ConfirmDelete) },
                enabled = state.deleteEnabled,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag(BabiesTags.DELETE_CONFIRM),
            ) { Text(stringResource(Res.string.babies_delete_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = { onAction(BabiesAction.CancelDelete) }, enabled = !state.deleting) {
                Text(stringResource(Res.string.babies_cancel))
            }
        },
    )
}
