package io.github.smellouk.littlebloom.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.DesignArt
import io.github.smellouk.littlebloom.core.designsystem.component.DesignImage
import io.github.smellouk.littlebloom.core.designsystem.component.LbIconBubble
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavigationRow
import io.github.smellouk.littlebloom.core.designsystem.component.LbNightModeToggle
import io.github.smellouk.littlebloom.core.designsystem.component.LbOnboardingScaffold
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextButton
import io.github.smellouk.littlebloom.core.designsystem.component.lbIsLargeFontScale
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.LegalDocument
import io.github.smellouk.littlebloom.core.model.OnboardingStep
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.feature.legal.LegalLoadFailed
import io.github.smellouk.littlebloom.feature.legal.LegalMarkdownBody
import io.github.smellouk.littlebloom.feature.settings.BabyProfileFields
import io.github.smellouk.littlebloom.feature.settings.MeasurementUnitDialog
import io.github.smellouk.littlebloom.feature.settings.ThemeDialog
import io.github.smellouk.littlebloom.feature.settings.ThemePreferenceRow
import io.github.smellouk.littlebloom.feature.settings.label
import io.github.smellouk.littlebloom.navigation.EmergencyTopBarAction
import io.github.smellouk.littlebloom.navigation.nightThemeToggleLabel
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.common_back
import io.github.smellouk.littlebloom.resources.onboarding_add_another_baby
import io.github.smellouk.littlebloom.resources.onboarding_babies_added
import io.github.smellouk.littlebloom.resources.onboarding_disclaimer_title
import io.github.smellouk.littlebloom.resources.onboarding_disclaimer_understand
import io.github.smellouk.littlebloom.resources.onboarding_finish
import io.github.smellouk.littlebloom.resources.onboarding_get_started
import io.github.smellouk.littlebloom.resources.onboarding_next_baby_title
import io.github.smellouk.littlebloom.resources.onboarding_privacy_bullets
import io.github.smellouk.littlebloom.resources.onboarding_privacy_title
import io.github.smellouk.littlebloom.resources.onboarding_profile_body
import io.github.smellouk.littlebloom.resources.onboarding_profile_title
import io.github.smellouk.littlebloom.resources.onboarding_read_privacy
import io.github.smellouk.littlebloom.resources.onboarding_read_terms
import io.github.smellouk.littlebloom.resources.onboarding_step
import io.github.smellouk.littlebloom.resources.onboarding_terms_accept
import io.github.smellouk.littlebloom.resources.onboarding_terms_bullets
import io.github.smellouk.littlebloom.resources.onboarding_terms_intro
import io.github.smellouk.littlebloom.resources.onboarding_terms_later
import io.github.smellouk.littlebloom.resources.onboarding_terms_title
import io.github.smellouk.littlebloom.resources.onboarding_terms_title_short
import io.github.smellouk.littlebloom.resources.onboarding_welcome_body
import io.github.smellouk.littlebloom.resources.onboarding_welcome_offline
import io.github.smellouk.littlebloom.resources.onboarding_welcome_title
import io.github.smellouk.littlebloom.resources.units_title
import org.jetbrains.compose.resources.StringArrayResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** Test tags of the onboarding flow (Maestro). */
object OnboardingTags {
    const val SCREEN = "onboarding_screen"
    const val NEXT = "onboarding_next"
    const val ACCEPT_DISCLAIMER = "onboarding_accept_disclaimer"
    const val ACCEPT_TERMS = "onboarding_accept_terms"
    const val READ_TERMS = "onboarding_read_terms"
    const val READ_PRIVACY = "onboarding_read_privacy"
    const val DONE = "onboarding_done"
    const val ADD_ANOTHER_BABY = "onboarding_add_another_baby"
    const val NIGHT_TOGGLE = "onboarding_night_toggle"
}

/**
 * One onboarding step in [LbOnboardingScaffold] (SCREENS.md §1): header with Back (from step 2),
 * Night toggle and Emergency; scrolling body; pinned primary button.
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
    val (primaryRes, primaryTag) = primaryButton(step)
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
            onBack = if (state.canGoBack) ({ onAction(OnboardingAction.Back) }) else null,
            backContentDescription = stringResource(Res.string.common_back),
            trailingActions = {
                LbNightModeToggle(
                    isNight = state.isNight,
                    contentDescription = nightThemeToggleLabel(state.isNight),
                    onToggle = { onAction(OnboardingAction.ToggleNight) },
                    modifier = Modifier.testTag(OnboardingTags.NIGHT_TOGGLE),
                )
                EmergencyTopBarAction(onClick = onEmergency)
            },
            primaryModifier = Modifier.testTag(primaryTag),
            modifier = modifier.testTag(OnboardingTags.SCREEN),
        ) {
            if (!state.isLoading) {
                when (step) {
                    OnboardingStep.WELCOME -> WelcomeStep(state, onAction)
                    OnboardingStep.DISCLAIMER -> DisclaimerStep(state, onLink)
                    OnboardingStep.TERMS_PRIVACY -> TermsStep(onReadDocument)
                    // DONE is never rendered: the app root switches to the main app.
                    OnboardingStep.BABY_PROFILE, OnboardingStep.DONE -> ProfileStep(state, onAction)
                }
            }
        }
    }
}

private fun primaryButton(step: OnboardingStep): Pair<StringResource, String> =
    when (step) {
        OnboardingStep.WELCOME -> Res.string.onboarding_get_started to OnboardingTags.NEXT
        OnboardingStep.DISCLAIMER -> Res.string.onboarding_disclaimer_understand to OnboardingTags.ACCEPT_DISCLAIMER
        OnboardingStep.TERMS_PRIVACY -> Res.string.onboarding_terms_accept to OnboardingTags.ACCEPT_TERMS
        OnboardingStep.BABY_PROFILE, OnboardingStep.DONE -> Res.string.onboarding_finish to OnboardingTags.DONE
    }

@Composable
private fun WelcomeStep(state: OnboardingUiState, onAction: (OnboardingAction) -> Unit) {
    if (!lbIsLargeFontScale()) DesignImage(DesignArt.Family, Modifier.fillMaxWidth().aspectRatio(2.6f))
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
    OnboardingTheme(state.themeMode, onAction)
    var choosingUnits by rememberSaveable { mutableStateOf(false) }
    LbNavigationRow(
        label = stringResource(Res.string.units_title),
        supportingText = stringResource(state.profile.measurementSystem.label),
        icon = LbIcons.Length,
        onClick = { choosingUnits = true },
        modifier = Modifier.testTag("measurement_units"),
    )
    if (choosingUnits) {
        MeasurementUnitDialog(
            selected = state.profile.measurementSystem,
            onSelect = {
                onAction(OnboardingAction.SetUnits(it))
                choosingUnits = false
            },
            onDismiss = { choosingUnits = false },
        )
    }
}

@Composable
private fun OnboardingTheme(mode: ThemeMode, onAction: (OnboardingAction) -> Unit, babyName: String? = null) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    ThemePreferenceRow(mode, onClick = { choosing = true })
    if (choosing) {
        ThemeDialog(
            mode,
            onSelect = { onAction(OnboardingAction.SetThemeMode(it)) },
            onDesign = { onAction(OnboardingAction.SetDesign(it)) },
            onDismiss = { choosing = false },
            babyName = babyName,
        )
    }
}

@Composable
private fun DisclaimerStep(
    state: OnboardingUiState,
    onLink: (String) -> Unit,
) {
    StepHeading(stringResource(Res.string.onboarding_disclaimer_title), Icons.Rounded.Favorite)
    val text = state.disclaimer
    when {
        text != null -> LegalMarkdownBody(text, onLink = onLink, showMeta = false)
        state.disclaimerLoadFailed -> LegalLoadFailed()
    }
}

@Composable
private fun TermsStep(onReadDocument: (LegalDocument) -> Unit) {
    StepHeading(stringResource(Res.string.onboarding_terms_title), LbIcons.Privacy)
    BodyText(stringResource(Res.string.onboarding_terms_intro))
    SummaryCard(
        title = stringResource(Res.string.onboarding_terms_title_short),
        bullets = Res.array.onboarding_terms_bullets,
        linkLabel = stringResource(Res.string.onboarding_read_terms),
        onReadFull = { onReadDocument(LegalDocument.TERMS) },
        tag = OnboardingTags.READ_TERMS,
    )
    SummaryCard(
        title = stringResource(Res.string.onboarding_privacy_title),
        bullets = Res.array.onboarding_privacy_bullets,
        linkLabel = stringResource(Res.string.onboarding_read_privacy),
        onReadFull = { onReadDocument(LegalDocument.PRIVACY) },
        tag = OnboardingTags.READ_PRIVACY,
    )
    BodyText(stringResource(Res.string.onboarding_terms_later), secondary = true)
}

@Composable
private fun SummaryCard(
    title: String,
    bullets: StringArrayResource,
    linkLabel: String,
    onReadFull: () -> Unit,
    tag: String,
) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = LittleBloomTheme.cardElevation,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            Modifier.padding(start = LbSpacing.cardPadding, end = LbSpacing.s2, top = LbSpacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Bullets(stringArrayResource(bullets))
            LbTextButton(
                linkLabel,
                onClick = onReadFull,
                icon = LbIcons.Chevron,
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
    val adding = state.addedBabies.isNotEmpty()
    StepHeading(
        stringResource(if (adding) Res.string.onboarding_next_baby_title else Res.string.onboarding_profile_title),
        Icons.Rounded.ChildCare,
    )
    if (adding) {
        BodyText(stringResource(Res.string.onboarding_babies_added, state.addedBabies.joinToString(", ")))
    } else {
        BodyText(stringResource(Res.string.onboarding_profile_body))
    }
    BabyProfileFields(
        form = state.profile,
        today = state.today,
        language = state.language,
        onChange = { onAction(OnboardingAction.UpdateProfile(it)) },
        collapseMeasurements = true,
        showColor = adding,
    )
    if (adding) OnboardingTheme(state.themeMode, onAction, state.profile.name.ifBlank { null })
    // Optional and low-key (PRD FR-25): single-baby families just tap Done.
    LbTextButton(
        text = stringResource(Res.string.onboarding_add_another_baby),
        onClick = { onAction(OnboardingAction.AddAnotherBaby) },
        modifier = Modifier.testTag(OnboardingTags.ADD_ANOTHER_BABY),
    )
}

@Composable
private fun StepHeading(text: String, icon: ImageVector) {
    if (lbIsLargeFontScale()) {
        StepTitle(text)
        return
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LbSpacing.s3),
    ) {
        LbIconBubble(icon, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
        StepTitle(text, Modifier.weight(1f))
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
            Row(
                Modifier.semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
            ) {
                Text("•", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.clearAndSetSemantics {})
                Text(item, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
