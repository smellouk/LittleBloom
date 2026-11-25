package io.github.smellouk.littlebloom.feature.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.LbIconBubble
import io.github.smellouk.littlebloom.core.designsystem.component.LbNightModeToggle
import io.github.smellouk.littlebloom.core.designsystem.component.LbOnboardingScaffold
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_backup
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_notifications
import io.github.smellouk.littlebloom.core.designsystem.resources.illus_welcome
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.core.model.OnboardingStep
import io.github.smellouk.littlebloom.feature.legal.LegalLoadFailed
import io.github.smellouk.littlebloom.feature.legal.LegalMarkdownBody
import io.github.smellouk.littlebloom.feature.settings.BabyProfileFields
import io.github.smellouk.littlebloom.navigation.EmergencyTopBarAction
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.common_back
import io.github.smellouk.littlebloom.resources.common_continue
import io.github.smellouk.littlebloom.resources.common_night_mode
import io.github.smellouk.littlebloom.resources.onboarding_backup_body
import io.github.smellouk.littlebloom.resources.onboarding_backup_reminder
import io.github.smellouk.littlebloom.resources.onboarding_backup_title
import io.github.smellouk.littlebloom.resources.onboarding_crash_never_sent
import io.github.smellouk.littlebloom.resources.onboarding_crash_never_sent_title
import io.github.smellouk.littlebloom.resources.onboarding_crash_privacy_link
import io.github.smellouk.littlebloom.resources.onboarding_crash_sent
import io.github.smellouk.littlebloom.resources.onboarding_crash_sent_title
import io.github.smellouk.littlebloom.resources.onboarding_crash_switch
import io.github.smellouk.littlebloom.resources.onboarding_crash_title
import io.github.smellouk.littlebloom.resources.onboarding_disclaimer_title
import io.github.smellouk.littlebloom.resources.onboarding_disclaimer_understand
import io.github.smellouk.littlebloom.resources.onboarding_done
import io.github.smellouk.littlebloom.resources.onboarding_get_started
import io.github.smellouk.littlebloom.resources.onboarding_later
import io.github.smellouk.littlebloom.resources.onboarding_notifications_allow
import io.github.smellouk.littlebloom.resources.onboarding_notifications_allowed
import io.github.smellouk.littlebloom.resources.onboarding_notifications_body
import io.github.smellouk.littlebloom.resources.onboarding_notifications_not_allowed
import io.github.smellouk.littlebloom.resources.onboarding_notifications_not_set_up
import io.github.smellouk.littlebloom.resources.onboarding_notifications_title
import io.github.smellouk.littlebloom.resources.onboarding_privacy_bullets
import io.github.smellouk.littlebloom.resources.onboarding_privacy_title
import io.github.smellouk.littlebloom.resources.onboarding_profile_body
import io.github.smellouk.littlebloom.resources.onboarding_profile_title
import io.github.smellouk.littlebloom.resources.onboarding_read_full_text
import io.github.smellouk.littlebloom.resources.onboarding_step
import io.github.smellouk.littlebloom.resources.onboarding_terms_accept
import io.github.smellouk.littlebloom.resources.onboarding_terms_bullets
import io.github.smellouk.littlebloom.resources.onboarding_terms_intro
import io.github.smellouk.littlebloom.resources.onboarding_terms_title
import io.github.smellouk.littlebloom.resources.onboarding_terms_title_short
import io.github.smellouk.littlebloom.resources.onboarding_welcome_body
import io.github.smellouk.littlebloom.resources.onboarding_welcome_offline
import io.github.smellouk.littlebloom.resources.onboarding_welcome_title
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringArrayResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import io.github.smellouk.littlebloom.core.designsystem.resources.Res as DsRes

/** Test tags of the onboarding flow (Maestro). */
object OnboardingTags {
    const val SCREEN = "onboarding_screen"
    const val NEXT = "onboarding_next"
    const val ACCEPT_DISCLAIMER = "onboarding_accept_disclaimer"
    const val ACCEPT_TERMS = "onboarding_accept_terms"
    const val ALLOW_NOTIFICATIONS = "onboarding_allow_notifications"
    const val LATER = "onboarding_later"
    const val CRASH_SWITCH = "onboarding_crash_switch"
    const val DONE = "onboarding_done"
    const val NIGHT_TOGGLE = "onboarding_night_toggle"
}

/**
 * One onboarding step in [LbOnboardingScaffold] (SCREENS.md §1): header with Back (from step 2),
 * Night toggle and Emergency; scrolling body; pinned primary (and optional "Later") button.
 */
@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onAction: (OnboardingAction) -> Unit,
    onEmergency: () -> Unit,
    onReadDocument: (LegalDocument) -> Unit,
    onLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val step = state.step
    val (primaryRes, primaryTag) = primaryButton(state)
    val stepText = stringResource(Res.string.onboarding_step, state.stepNumber, state.totalSteps)
    // Keyed by step: each step starts scrolled to the top (the scaffold owns the scroll state).
    key(step) {
        LbOnboardingScaffold(
            stepText = stepText,
            currentStep = state.stepNumber,
            totalSteps = state.totalSteps,
            primaryLabel = stringResource(primaryRes),
            onPrimary = { onAction(OnboardingAction.Primary) },
            primaryEnabled =
                !state.isBusy && !state.isLoading && !(step == OnboardingStep.DISCLAIMER && state.disclaimer == null),
            secondaryLabel =
                if (step == OnboardingStep.NOTIFICATIONS && !state.notificationsRequested) {
                    stringResource(Res.string.onboarding_later)
                } else {
                    null
                },
            onSecondary = { onAction(OnboardingAction.Later) },
            onBack = if (state.canGoBack) ({ onAction(OnboardingAction.Back) }) else null,
            backContentDescription = stringResource(Res.string.common_back),
            trailingActions = {
                LbNightModeToggle(
                    isNight = state.isNight,
                    contentDescription = stringResource(Res.string.common_night_mode),
                    onToggle = { onAction(OnboardingAction.ToggleNight) },
                    modifier = Modifier.testTag(OnboardingTags.NIGHT_TOGGLE),
                )
                EmergencyTopBarAction(onClick = onEmergency)
            },
            primaryModifier = Modifier.testTag(primaryTag),
            secondaryModifier = Modifier.testTag(OnboardingTags.LATER),
            modifier = modifier.testTag(OnboardingTags.SCREEN),
        ) {
            if (!state.isLoading) {
                when (step) {
                    OnboardingStep.WELCOME -> WelcomeStep()
                    OnboardingStep.DISCLAIMER -> DisclaimerStep(state, onLink)
                    OnboardingStep.TERMS_PRIVACY -> TermsStep(onReadDocument)
                    OnboardingStep.BABY_PROFILE -> ProfileStep(state, onAction)
                    OnboardingStep.NOTIFICATIONS -> NotificationsStep(state)
                    OnboardingStep.CRASH_REPORTING -> CrashStep(state, onAction, onReadDocument)
                    OnboardingStep.BACKUP_TIP, OnboardingStep.DONE -> BackupStep()
                }
            }
        }
    }
}

private fun primaryButton(state: OnboardingUiState): Pair<StringResource, String> =
    when (state.step) {
        OnboardingStep.WELCOME -> Res.string.onboarding_get_started to OnboardingTags.NEXT
        OnboardingStep.DISCLAIMER -> Res.string.onboarding_disclaimer_understand to OnboardingTags.ACCEPT_DISCLAIMER
        OnboardingStep.TERMS_PRIVACY -> Res.string.onboarding_terms_accept to OnboardingTags.ACCEPT_TERMS
        OnboardingStep.NOTIFICATIONS ->
            if (state.notificationsRequested) {
                Res.string.common_continue to OnboardingTags.NEXT
            } else {
                Res.string.onboarding_notifications_allow to OnboardingTags.ALLOW_NOTIFICATIONS
            }
        OnboardingStep.BACKUP_TIP, OnboardingStep.DONE -> Res.string.onboarding_done to OnboardingTags.DONE
        OnboardingStep.BABY_PROFILE, OnboardingStep.CRASH_REPORTING -> Res.string.common_continue to OnboardingTags.NEXT
    }

@Composable
private fun WelcomeStep() {
    Illustration(DsRes.drawable.illus_welcome)
    StepTitle(stringResource(Res.string.onboarding_welcome_title))
    BodyText(stringResource(Res.string.onboarding_welcome_body))
    Row(horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3)) {
        Icon(
            LbIcons.Encrypted,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 2.dp),
        )
        BodyText(stringResource(Res.string.onboarding_welcome_offline))
    }
}

@Composable
private fun DisclaimerStep(
    state: OnboardingUiState,
    onLink: (String) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
    ) {
        LbIconBubble(
            Icons.Rounded.Favorite,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            size = 48.dp,
        )
        StepTitle(stringResource(Res.string.onboarding_disclaimer_title), Modifier.weight(1f))
    }
    val text = state.disclaimer
    when {
        text != null -> LegalMarkdownBody(text, onLink = onLink, showMeta = false)
        state.disclaimerLoadFailed -> LegalLoadFailed()
    }
}

@Composable
private fun TermsStep(onReadDocument: (LegalDocument) -> Unit) {
    StepTitle(stringResource(Res.string.onboarding_terms_title))
    BodyText(stringResource(Res.string.onboarding_terms_intro))
    SummaryCard(
        title = stringResource(Res.string.onboarding_terms_title_short),
        bullets = Res.array.onboarding_terms_bullets,
        onReadFull = { onReadDocument(LegalDocument.TERMS) },
        tag = "onboarding_read_terms",
    )
    SummaryCard(
        title = stringResource(Res.string.onboarding_privacy_title),
        bullets = Res.array.onboarding_privacy_bullets,
        onReadFull = { onReadDocument(LegalDocument.PRIVACY) },
        tag = "onboarding_read_privacy",
    )
}

@Composable
private fun SummaryCard(
    title: String,
    bullets: StringArrayResource,
    onReadFull: () -> Unit,
    tag: String,
) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            Modifier.padding(start = LbSpacing.cardPadding, end = LbSpacing.s2, top = LbSpacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Bullets(stringArrayResource(bullets))
            LbTextButton(
                stringResource(Res.string.onboarding_read_full_text),
                onClick = onReadFull,
                modifier = Modifier.testTag(tag),
            )
        }
    }
}

@Composable
private fun ProfileStep(
    state: OnboardingUiState,
    onAction: (OnboardingAction) -> Unit,
) {
    StepTitle(stringResource(Res.string.onboarding_profile_title))
    BodyText(stringResource(Res.string.onboarding_profile_body))
    BabyProfileFields(
        form = state.profile,
        today = state.today,
        language = state.language,
        onChange = { onAction(OnboardingAction.UpdateProfile(it)) },
    )
}

@Composable
private fun NotificationsStep(state: OnboardingUiState) {
    Illustration(DsRes.drawable.illus_notifications)
    StepTitle(stringResource(Res.string.onboarding_notifications_title))
    BodyText(stringResource(Res.string.onboarding_notifications_body))
    if (state.notificationsRequested || state.notificationsGranted) {
        Row(
            Modifier.semantics(mergeDescendants = true) {}.testTag("onboarding_notifications_status"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
        ) {
            Icon(
                if (state.notificationsGranted) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                contentDescription = null,
                tint =
                    if (state.notificationsGranted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
            BodyText(
                stringResource(
                    if (state.notificationsGranted) {
                        Res.string.onboarding_notifications_allowed
                    } else {
                        Res.string.onboarding_notifications_not_allowed
                    },
                ),
            )
        }
        BodyText(stringResource(Res.string.onboarding_notifications_not_set_up), secondary = true)
    }
}

@Composable
private fun CrashStep(
    state: OnboardingUiState,
    onAction: (OnboardingAction) -> Unit,
    onReadDocument: (LegalDocument) -> Unit,
) {
    StepTitle(stringResource(Res.string.onboarding_crash_title))
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            Modifier
                .heightIn(min = LbSizes.primaryButtonHeight)
                .toggleable(
                    value = state.crashReportingEnabled,
                    role = Role.Switch,
                    onValueChange = { onAction(OnboardingAction.SetCrashReporting(it)) },
                ).padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s2)
                .testTag(OnboardingTags.CRASH_SWITCH),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.onboarding_crash_switch),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = state.crashReportingEnabled, onCheckedChange = null)
        }
    }
    Text(stringResource(Res.string.onboarding_crash_sent_title), style = MaterialTheme.typography.titleMedium)
    Bullets(stringArrayResource(Res.array.onboarding_crash_sent))
    Text(stringResource(Res.string.onboarding_crash_never_sent_title), style = MaterialTheme.typography.titleMedium)
    Bullets(stringArrayResource(Res.array.onboarding_crash_never_sent))
    LbTextButton(stringResource(Res.string.onboarding_crash_privacy_link), onClick = {
        onReadDocument(LegalDocument.PRIVACY)
    })
}

@Composable
private fun BackupStep() {
    Illustration(DsRes.drawable.illus_backup)
    StepTitle(stringResource(Res.string.onboarding_backup_title))
    BodyText(stringResource(Res.string.onboarding_backup_body))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
    ) {
        Icon(LbIcons.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        BodyText(stringResource(Res.string.onboarding_backup_reminder), secondary = true)
    }
}

/** Decorative; dropped at font scale ≥ 1.5 (SCREENS.md §1) and in Night (stays dim). */
@Composable
private fun Illustration(resource: DrawableResource) {
    if (LocalDensity.current.fontScale >= ILLUSTRATION_MAX_FONT_SCALE || LittleBloomTheme.colors.isNight) return
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Image(
            vectorResource(resource),
            contentDescription = null,
            modifier = Modifier.size(width = 160.dp, height = 120.dp).clearAndSetSemantics {},
        )
    }
}

@Composable
private fun StepTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.semantics { heading() },
    )
}

@Composable
private fun BodyText(
    text: String,
    secondary: Boolean = false,
) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = if (secondary) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun Bullets(items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(LbSpacing.s1)) {
        items.forEach { item ->
            Row(horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2)) {
                Text("•", style = MaterialTheme.typography.bodyLarge)
                Text(item, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

private const val ILLUSTRATION_MAX_FONT_SCALE = 1.5f
