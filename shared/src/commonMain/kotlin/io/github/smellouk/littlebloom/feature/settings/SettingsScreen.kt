package io.github.smellouk.littlebloom.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Start
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.DesignArt
import io.github.smellouk.littlebloom.core.designsystem.component.DesignMasthead
import io.github.smellouk.littlebloom.core.designsystem.component.IllustrationChoices
import io.github.smellouk.littlebloom.core.designsystem.component.LbConfirmDialog
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavigationRow
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.component.RevealTarget
import io.github.smellouk.littlebloom.core.designsystem.component.SelectionReveal
import io.github.smellouk.littlebloom.core.designsystem.component.keepMastheadAttached
import io.github.smellouk.littlebloom.core.designsystem.component.label
import io.github.smellouk.littlebloom.core.designsystem.component.rememberRevealSource
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.designsystem.theme.LocalVisualDesign
import io.github.smellouk.littlebloom.core.model.StartPage
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.model.VisualDesign
import io.github.smellouk.littlebloom.feature.legal.formatDate
import io.github.smellouk.littlebloom.navigation.MainScreenScaffold
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.common_cancel
import io.github.smellouk.littlebloom.resources.common_done
import io.github.smellouk.littlebloom.resources.common_off
import io.github.smellouk.littlebloom.resources.common_on
import io.github.smellouk.littlebloom.resources.learn_title
import io.github.smellouk.littlebloom.resources.nav_feeding
import io.github.smellouk.littlebloom.resources.nav_home
import io.github.smellouk.littlebloom.resources.settings_about
import io.github.smellouk.littlebloom.resources.settings_about_version
import io.github.smellouk.littlebloom.resources.settings_animations
import io.github.smellouk.littlebloom.resources.settings_animations_supporting
import io.github.smellouk.littlebloom.resources.settings_babies
import io.github.smellouk.littlebloom.resources.settings_babies_add_another
import io.github.smellouk.littlebloom.resources.settings_baby_add
import io.github.smellouk.littlebloom.resources.settings_baby_born
import io.github.smellouk.littlebloom.resources.settings_backup
import io.github.smellouk.littlebloom.resources.settings_backup_supporting
import io.github.smellouk.littlebloom.resources.settings_crash_explainer_text
import io.github.smellouk.littlebloom.resources.settings_crash_explainer_title
import io.github.smellouk.littlebloom.resources.settings_crash_reports
import io.github.smellouk.littlebloom.resources.settings_crash_reports_supporting
import io.github.smellouk.littlebloom.resources.settings_crash_turn_on
import io.github.smellouk.littlebloom.resources.settings_delete_all
import io.github.smellouk.littlebloom.resources.settings_delete_back_up_first
import io.github.smellouk.littlebloom.resources.settings_delete_confirm
import io.github.smellouk.littlebloom.resources.settings_delete_failed
import io.github.smellouk.littlebloom.resources.settings_delete_text
import io.github.smellouk.littlebloom.resources.settings_delete_title
import io.github.smellouk.littlebloom.resources.settings_emergency_info
import io.github.smellouk.littlebloom.resources.settings_export
import io.github.smellouk.littlebloom.resources.settings_export_supporting
import io.github.smellouk.littlebloom.resources.settings_flavor_foss
import io.github.smellouk.littlebloom.resources.settings_flavor_ios
import io.github.smellouk.littlebloom.resources.settings_flavor_play
import io.github.smellouk.littlebloom.resources.settings_group_appearance
import io.github.smellouk.littlebloom.resources.settings_group_babies
import io.github.smellouk.littlebloom.resources.settings_group_baby
import io.github.smellouk.littlebloom.resources.settings_group_data
import io.github.smellouk.littlebloom.resources.settings_group_learning
import io.github.smellouk.littlebloom.resources.settings_group_privacy
import io.github.smellouk.littlebloom.resources.settings_group_reminders
import io.github.smellouk.littlebloom.resources.settings_group_safety
import io.github.smellouk.littlebloom.resources.settings_keep_screen_on
import io.github.smellouk.littlebloom.resources.settings_keep_screen_on_supporting
import io.github.smellouk.littlebloom.resources.settings_reminders
import io.github.smellouk.littlebloom.resources.settings_reminders_not_set_up
import io.github.smellouk.littlebloom.resources.settings_reminders_paused
import io.github.smellouk.littlebloom.resources.settings_secure_screen
import io.github.smellouk.littlebloom.resources.settings_secure_screen_supporting
import io.github.smellouk.littlebloom.resources.settings_secure_screen_supporting_ios
import io.github.smellouk.littlebloom.resources.settings_show_baby_name
import io.github.smellouk.littlebloom.resources.settings_show_baby_name_supporting
import io.github.smellouk.littlebloom.resources.settings_start_page
import io.github.smellouk.littlebloom.resources.settings_start_page_supporting
import io.github.smellouk.littlebloom.resources.settings_theme
import io.github.smellouk.littlebloom.resources.settings_theme_dark
import io.github.smellouk.littlebloom.resources.settings_theme_light
import io.github.smellouk.littlebloom.resources.settings_theme_night
import io.github.smellouk.littlebloom.resources.settings_theme_system
import io.github.smellouk.littlebloom.resources.settings_title
import io.github.smellouk.littlebloom.resources.studio_mode
import io.github.smellouk.littlebloom.resources.studio_profile_theme
import io.github.smellouk.littlebloom.resources.units_title
import io.github.smellouk.littlebloom.testTagsAsResourceIds
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Test tags of the Settings screen (Maestro). */
object SettingsTags {
    const val SCREEN = "settings_screen"
    const val BABY = "settings_baby"
    const val BABIES = "settings_babies"
    const val REMINDERS = "settings_reminders"
    const val THEME = "settings_theme"
    const val KEEP_SCREEN_ON = "settings_keep_screen_on"
    const val ANIMATIONS = "settings_animations"
    const val START_PAGE = "settings_start_page"
    const val BACKUP = "settings_backup"
    const val EXPORT = "settings_export"
    const val SHOW_BABY_NAME = "settings_show_baby_name"
    const val SECURE_SCREEN = "settings_secure_screen"
    const val CRASH_REPORTS = "settings_crash_reports"
    const val DELETE_ALL = "settings_delete_all"
    const val DELETE_CONFIRM = "settings_delete_confirm"
    const val EMERGENCY_INFO = "settings_emergency_info"
    const val ABOUT = "settings_about"
}

/** Navigation targets of the Settings screen. */
data class SettingsNavigation(
    val onBabyProfile: () -> Unit = {},
    val onBabies: () -> Unit = {},
    val onReminders: () -> Unit = {},
    val onBackup: () -> Unit = {},
    val onExport: () -> Unit = {},
    val onEmergency: () -> Unit = {},
    val onAboutLegal: () -> Unit = {},
    val onLearn: () -> Unit = {},
)

/** Settings (SCREENS.md §10): grouped list; "Delete all data" at the bottom of Privacy & security. */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    navigation: SettingsNavigation,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    MainScreenScaffold(
        title = null,
        artwork = DesignArt.Settings,
        artworkScrollState = scrollState,
        onEmergency = navigation.onEmergency,
        modifier = modifier.testTag(SettingsTags.SCREEN),
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .keepMastheadAttached()
                .verticalScroll(scrollState)
                .padding(bottom = LbSpacing.s6),
        ) {
            DesignMasthead(
                stringResource(Res.string.settings_title),
                DesignArt.Settings,
                subtitle = state.baby?.name,
            )
            BabySettingsRows(state, navigation)

            SettingsGroupHeader(stringResource(Res.string.settings_group_reminders))
            SettingsNavRow(
                title = stringResource(Res.string.settings_reminders),
                supporting = state.reminderSummary?.let { stringResource(it.label()) },
                icon = LbIcons.Reminder,
                onClick = navigation.onReminders,
                modifier = Modifier.testTag(SettingsTags.REMINDERS),
            )

            SettingsGroupHeader(stringResource(Res.string.settings_group_appearance))
            ThemePreferenceRow(
                state.themeMode,
                onClick = { onAction(SettingsAction.OpenTheme) },
                modifier = Modifier.padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s1),
            )
            SettingsNavRow(
                title = stringResource(Res.string.settings_start_page),
                supporting =
                    stringResource(state.startPage.label()) + "\n" +
                        stringResource(Res.string.settings_start_page_supporting),
                icon = Icons.Rounded.Start,
                onClick = { onAction(SettingsAction.OpenStartPage) },
                modifier = Modifier.testTag(SettingsTags.START_PAGE),
            )

            SettingsNavRow(
                title = stringResource(Res.string.units_title),
                supporting = stringResource(state.measurementSystem.label),
                icon = LbIcons.Length,
                onClick = { onAction(SettingsAction.OpenUnits) },
                modifier = Modifier.testTag("measurement_units"),
            )
            SettingsSwitchRow(
                title = stringResource(Res.string.settings_keep_screen_on),
                supporting = stringResource(Res.string.settings_keep_screen_on_supporting),
                icon = LbIcons.Feeding,
                checked = state.keepScreenOnWhileFeeding,
                onCheckedChange = { onAction(SettingsAction.SetKeepScreenOnWhileFeeding(it)) },
                modifier = Modifier.testTag(SettingsTags.KEEP_SCREEN_ON),
            )
            SettingsSwitchRow(
                title = stringResource(Res.string.settings_animations),
                supporting = stringResource(Res.string.settings_animations_supporting),
                icon = Icons.Rounded.Animation,
                checked = state.animationsEnabled,
                onCheckedChange = { onAction(SettingsAction.SetAnimations(it)) },
                modifier = Modifier.testTag(SettingsTags.ANIMATIONS),
            )

            SettingsGroupHeader(stringResource(Res.string.settings_group_data))
            SettingsNavRow(
                title = stringResource(Res.string.settings_backup),
                supporting = stringResource(Res.string.settings_backup_supporting),
                icon = LbIcons.Backup,
                onClick = navigation.onBackup,
                modifier = Modifier.testTag(SettingsTags.BACKUP),
            )
            SettingsNavRow(
                title = stringResource(Res.string.settings_export),
                supporting = stringResource(Res.string.settings_export_supporting),
                icon = Icons.Rounded.Download,
                onClick = navigation.onExport,
                modifier = Modifier.testTag(SettingsTags.EXPORT),
            )

            SettingsGroupHeader(stringResource(Res.string.settings_group_privacy))
            BabyNamePrivacySetting(
                showName = state.showBabyNameOnLockScreen,
                onCheckedChange = { onAction(SettingsAction.SetShowBabyNameOnLockScreen(it)) },
            )
            SettingsSwitchRow(
                title = stringResource(Res.string.settings_secure_screen),
                supporting =
                    stringResource(
                        if (state.secureScreenBlocksScreenshots) {
                            Res.string.settings_secure_screen_supporting
                        } else {
                            Res.string.settings_secure_screen_supporting_ios
                        },
                    ),
                icon = Icons.Rounded.VisibilityOff,
                checked = state.secureScreenEnabled,
                onCheckedChange = { onAction(SettingsAction.SetSecureScreen(it)) },
                modifier = Modifier.testTag(SettingsTags.SECURE_SCREEN),
            )
            if (state.hasCrashReporting) {
                SettingsSwitchRow(
                    title = stringResource(Res.string.settings_crash_reports),
                    supporting = stringResource(Res.string.settings_crash_reports_supporting),
                    icon = LbIcons.Privacy,
                    checked = state.crashReportingEnabled,
                    onCheckedChange = { onAction(SettingsAction.SetCrashReporting(it)) },
                    modifier = Modifier.testTag(SettingsTags.CRASH_REPORTS),
                )
            }
            SettingsNavRow(
                title = stringResource(Res.string.settings_delete_all),
                icon = Icons.Rounded.DeleteForever,
                titleColor = MaterialTheme.colorScheme.error,
                onClick = { onAction(SettingsAction.RequestDeleteAll) },
                modifier = Modifier.testTag(SettingsTags.DELETE_ALL),
            )

            SettingsGroupHeader(stringResource(Res.string.settings_group_safety))
            SettingsNavRow(
                title = stringResource(Res.string.settings_emergency_info),
                icon = LbIcons.Emergency,
                onClick = navigation.onEmergency,
                modifier = Modifier.testTag(SettingsTags.EMERGENCY_INFO),
            )

            SettingsGroupHeader(stringResource(Res.string.settings_group_learning))
            SettingsNavRow(
                title = stringResource(Res.string.learn_title),
                icon = LbIcons.Library,
                onClick = navigation.onLearn,
                modifier = Modifier.testTag("settings_learn"),
            )

            SettingsGroupHeader(stringResource(Res.string.settings_about))
            SettingsNavRow(
                title = stringResource(Res.string.settings_about),
                supporting =
                    stringResource(
                        Res.string.settings_about_version,
                        state.versionName,
                        state.versionCode,
                        flavorLabel(state.flavor),
                    ),
                icon = LbIcons.Info,
                onClick = navigation.onAboutLegal,
                modifier = Modifier.testTag(SettingsTags.ABOUT),
            )
        }
    }
    when (state.dialog) {
        SettingsDialog.NONE -> Unit
        SettingsDialog.THEME ->
            ThemeDialog(
                selected = state.themeMode,
                babyName = state.baby?.name,
                onDesign = { onAction(SettingsAction.SetDesign(it)) },
                onSelect = { onAction(SettingsAction.SetThemeMode(it)) },
                onDismiss = { onAction(SettingsAction.DismissDialog) },
            )
        SettingsDialog.UNITS ->
            MeasurementUnitDialog(
                selected = state.measurementSystem,
                onSelect = { onAction(SettingsAction.SetUnits(it)) },
                onDismiss = { onAction(SettingsAction.DismissDialog) },
            )
        SettingsDialog.START_PAGE ->
            ChoiceDialog(onDismiss = { onAction(SettingsAction.DismissDialog) }) {
                StartPageDialogContent(
                    selected = state.startPage,
                    onSelect = { onAction(SettingsAction.SetStartPage(it)) },
                    onDismiss = { onAction(SettingsAction.DismissDialog) },
                )
            }
        SettingsDialog.CRASH_REPORTS_EXPLAINER ->
            LbConfirmDialog(
                title = stringResource(Res.string.settings_crash_explainer_title),
                text = stringResource(Res.string.settings_crash_explainer_text),
                confirmLabel = stringResource(Res.string.settings_crash_turn_on),
                dismissLabel = stringResource(Res.string.common_cancel),
                onConfirm = { onAction(SettingsAction.ConfirmCrashReporting) },
                onDismiss = { onAction(SettingsAction.DismissDialog) },
            )
        SettingsDialog.DELETE_ALL ->
            DeleteAllDialog(
                isDeleting = state.isDeleting,
                failed = state.deleteFailed,
                onBackUpFirst = {
                    onAction(SettingsAction.DismissDialog)
                    navigation.onBackup()
                },
                onConfirm = { onAction(SettingsAction.ConfirmDeleteAll) },
                onDismiss = { onAction(SettingsAction.DismissDialog) },
            )
    }
}

private fun ThemeMode.label(): StringResource =
    when (this) {
        ThemeMode.SYSTEM -> Res.string.settings_theme_system
        ThemeMode.LIGHT -> Res.string.settings_theme_light
        ThemeMode.DARK -> Res.string.settings_theme_dark
        ThemeMode.NIGHT -> Res.string.settings_theme_night
    }

private fun StartPage.label(): StringResource =
    when (this) {
        StartPage.HOME -> Res.string.nav_home
        StartPage.FEEDING -> Res.string.nav_feeding
    }

private fun ReminderSummary.label(): StringResource =
    when (this) {
        ReminderSummary.NOT_SET_UP -> Res.string.settings_reminders_not_set_up
        ReminderSummary.OFF -> Res.string.common_off
        ReminderSummary.ON -> Res.string.common_on
        ReminderSummary.PAUSED -> Res.string.settings_reminders_paused
    }

@Composable
internal fun ThemePreferenceRow(mode: ThemeMode, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val design = stringResource(LocalVisualDesign.current.label())
    LbNavigationRow(
        label = stringResource(Res.string.settings_theme),
        supportingText = "$design · ${stringResource(mode.label())}",
        icon = Icons.Rounded.Palette,
        onClick = onClick,
        modifier = modifier.testTag(SettingsTags.THEME),
    )
}

@Composable
internal fun ThemeDialog(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    onDesign: (VisualDesign) -> Unit,
    onDismiss: () -> Unit,
    babyName: String? = null,
) {
    ChoiceDialog(
        onDismiss,
    ) {
        // The modal has its own window, so capture both it and the screen underneath.
        SelectionReveal(setOf(RevealTarget.Mode(selected), RevealTarget.Design(LocalVisualDesign.current))) {
            ThemeDialogContent(selected, onSelect, onDismiss, onDesign = onDesign, babyName = babyName)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChoiceDialog(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    BasicAlertDialog(onDismissRequest = onDismiss) { content() }
}

/** A single chooser for the baby's illustration collection and display mode. Both preview immediately. */
@Composable
fun ThemeDialogContent(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onDesign: (VisualDesign) -> Unit = {},
    babyName: String? = null,
) {
    Surface(
        modifier.testTagsAsResourceIds().widthIn(min = 280.dp, max = 560.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = LittleBloomTheme.cardElevation,
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                babyName?.let { stringResource(Res.string.studio_profile_theme, it) }
                    ?: stringResource(Res.string.settings_theme),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                IllustrationChoices(onDesign)
                Text(
                    stringResource(Res.string.studio_mode),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(vertical = 8.dp).semantics { heading() },
                )
                Column(Modifier.selectableGroup()) {
                    ThemeMode.entries.forEach { mode ->
                        val source = rememberRevealSource()
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .then(source.modifier)
                                .selectable(selected == mode, role = Role.RadioButton) {
                                    source.switchTo(RevealTarget.Mode(mode)) { onSelect(mode) }
                                }.testTag("${SettingsTags.THEME}_${mode.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RadioButton(selected == mode, onClick = null)
                            Text(stringResource(mode.label()))
                        }
                    }
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End).testTag("theme_done")) {
                Text(stringResource(Res.string.common_done))
            }
        }
    }
}

/**
 * Start page: Home / Feeding, with what it means. Saved at once; it applies on the next fresh
 * launch, so picking it never navigates away from Settings. Public for screenshots.
 */
@Composable
fun StartPageDialogContent(
    selected: StartPage,
    onSelect: (StartPage) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoiceDialogContent(
        title = stringResource(Res.string.settings_start_page),
        options = StartPage.entries,
        selected = selected,
        label = { stringResource(it.label()) },
        tag = { "${SettingsTags.START_PAGE}_${it.name.lowercase()}" },
        onSelect = onSelect,
        onDismiss = onDismiss,
        modifier = modifier,
        footnote = stringResource(Res.string.settings_start_page_supporting),
    )
}

@Composable
internal fun <T> ChoiceDialogContent(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    tag: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    footnote: String? = null,
    supporting: (@Composable (T) -> String)? = null,
) {
    Surface(
        modifier = modifier.testTagsAsResourceIds().widthIn(min = 280.dp, max = 560.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(Modifier.padding(vertical = LbSpacing.s6)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = LbSpacing.s6).semantics { heading() },
            )
            if (footnote != null) {
                Text(
                    footnote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = LbSpacing.s6, end = LbSpacing.s6, top = LbSpacing.s2),
                )
            }
            Column(
                Modifier
                    .weight(
                        1f,
                        fill = false,
                    ).verticalScroll(rememberScrollState())
                    .padding(vertical = LbSpacing.s3)
                    .selectableGroup(),
            ) {
                options.forEach { option ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = LbSizes.minTouchTarget)
                            .selectable(selected = option == selected, role = Role.RadioButton) { onSelect(option) }
                            .padding(horizontal = LbSpacing.s6)
                            .testTag(tag(option)),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
                    ) {
                        RadioButton(selected = option == selected, onClick = null)
                        Column(Modifier.padding(vertical = LbSpacing.s1)) {
                            Text(label(option), style = MaterialTheme.typography.bodyLarge)
                            supporting?.let {
                                Text(
                                    it(option),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            TextButton(
                onClick = onDismiss,
                modifier =
                    Modifier
                        .align(Alignment.End)
                        .padding(end = LbSpacing.s4)
                        .heightIn(min = LbSizes.minTouchTarget),
            ) { Text(stringResource(Res.string.common_cancel), style = MaterialTheme.typography.labelLarge) }
        }
    }
}

/**
 * "Delete all data" confirmation (SCREENS.md §10): consequence text, a "Back up first" link and an
 * error-coloured text button. Same surface and tokens as `LbDialogContent` (DESIGN_SYSTEM.md §8.11).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DeleteAllDialog(
    isDeleting: Boolean,
    failed: Boolean,
    onBackUpFirst: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    BasicAlertDialog(onDismissRequest = { if (!isDeleting) onDismiss() }) {
        DeleteAllDialogContent(isDeleting, failed, onBackUpFirst, onConfirm, onDismiss)
    }
}

/** Content of the delete dialog; public for screenshot tests. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeleteAllDialogContent(
    isDeleting: Boolean,
    failed: Boolean,
    onBackUpFirst: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.testTagsAsResourceIds().widthIn(min = 280.dp, max = 560.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(Modifier.padding(LbSpacing.s6), verticalArrangement = Arrangement.spacedBy(LbSpacing.s4)) {
            Text(
                stringResource(Res.string.settings_delete_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(Res.string.settings_delete_text),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (failed) {
                Text(
                    stringResource(Res.string.settings_delete_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            LbTextButton(
                stringResource(Res.string.settings_delete_back_up_first),
                onClick = onBackUpFirst,
                icon = LbIcons.Backup,
            )
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(LbSpacing.s1),
            ) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isDeleting,
                    modifier = Modifier.heightIn(min = LbSizes.minTouchTarget),
                ) { Text(stringResource(Res.string.common_cancel), style = MaterialTheme.typography.labelLarge) }
                TextButton(
                    onClick = onConfirm,
                    enabled = !isDeleting,
                    modifier = Modifier.heightIn(min = LbSizes.minTouchTarget).testTag(SettingsTags.DELETE_CONFIRM),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(
                        stringResource(Res.string.settings_delete_confirm),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

/** Distribution name for the version line (SCREENS.md §16). */
@Composable
fun flavorLabel(flavor: String): String =
    when (flavor) {
        "foss" -> stringResource(Res.string.settings_flavor_foss)
        "play" -> stringResource(Res.string.settings_flavor_play)
        "ios" -> stringResource(Res.string.settings_flavor_ios)
        else -> flavor
    }

/**
 * One baby: the profile row as before, plus a low-key "Twins or more? Add a baby". Two or more:
 * a single "Babies" row (PRD FR-25) that opens Settings → Babies.
 */
@Composable
private fun BabySettingsRows(
    state: SettingsUiState,
    navigation: SettingsNavigation,
) {
    if (state.babies.size > 1) {
        SettingsGroupHeader(stringResource(Res.string.settings_group_babies))
        SettingsNavRow(
            title = stringResource(Res.string.settings_babies),
            supporting = state.babies.joinToString(", ") { it.name },
            icon = Icons.Rounded.ChildCare,
            onClick = navigation.onBabies,
            modifier = Modifier.testTag(SettingsTags.BABIES),
        )
        return
    }
    SettingsGroupHeader(stringResource(Res.string.settings_group_baby))
    val baby = state.baby
    SettingsNavRow(
        title = baby?.name ?: stringResource(Res.string.settings_baby_add),
        supporting =
            baby?.let {
                stringResource(
                    Res.string.settings_baby_born,
                    formatDate(it.birthDate, state.language),
                )
            },
        icon = Icons.Rounded.ChildCare,
        onClick = navigation.onBabyProfile,
        modifier = Modifier.testTag(SettingsTags.BABY),
    )
    if (baby != null) {
        SettingsNavRow(
            title = stringResource(Res.string.settings_babies_add_another),
            icon = Icons.Rounded.GroupAdd,
            onClick = navigation.onBabies,
            modifier = Modifier.testTag(SettingsTags.BABIES),
        )
    }
}

@Composable
internal fun BabyNamePrivacySetting(showName: Boolean, onCheckedChange: (Boolean) -> Unit) {
    SettingsSwitchRow(
        title = stringResource(Res.string.settings_show_baby_name),
        supporting = stringResource(Res.string.settings_show_baby_name_supporting),
        icon = Icons.Rounded.ChildCare,
        checked = showName,
        onCheckedChange = onCheckedChange,
        modifier = Modifier.testTag(SettingsTags.SHOW_BABY_NAME),
    )
}
