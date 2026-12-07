package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSizes
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing

/**
 * Segmented step progress (DESIGN_SYSTEM.md §8.15): one segment per step; done
 * `primaryContainer`, current `primary`, to-do `surfaceContainerHighest`. One accessibility node.
 *
 * @param currentStep 1-based.
 * @param contentDescription "Step 2 of 7" / "Schritt 2 von 7".
 */
@Composable
public fun LbStepProgressIndicator(
    currentStep: Int,
    totalSteps: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clearAndSetSemantics { this.contentDescription = contentDescription },
        horizontalArrangement = Arrangement.spacedBy(LbSpacing.s1),
    ) {
        for (step in 1..totalSteps) {
            val segment = Modifier.weight(1f).height(8.dp)
            when {
                step < currentStep -> Box(segment.background(MaterialTheme.colorScheme.primaryContainer, CircleShape))
                step == currentStep -> Box(segment.background(MaterialTheme.colorScheme.primary, CircleShape))
                else -> Box(segment.background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape))
            }
        }
    }
}

/**
 * Content-sized header shared by onboarding, the legal reader and re-acceptance: row 1 = Back ·
 * flexible space · [trailingActions] (Night toggle, Emergency pill); row 2 = [title] (wraps
 * freely); row 3 = optional progress.
 *
 * @param onBack `null` hides the back button (first step).
 * @param backContentDescription "Back" / "Zurück".
 */
@Composable
public fun LbFlowHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backContentDescription: String? = null,
    trailingActions: @Composable () -> Unit = {},
    progress: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(studioCoverColor())
            .statusBarsPadding()
            .padding(horizontal = LbSpacing.s4, vertical = LbSpacing.s2),
        verticalArrangement = Arrangement.spacedBy(LbSpacing.s2),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.size(LbSizes.minTouchTarget)) {
                    Icon(LbIcons.Back, contentDescription = backContentDescription)
                }
            }
            val profile = LocalHeaderProfile.current
            if (profile == null) {
                Spacer(Modifier.weight(1f).height(LbSizes.minTouchTarget))
            } else {
                Box(Modifier.weight(1f)) { profile() }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(LbSpacing.s2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                trailingActions()
            }
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        progress?.invoke()
    }
}

/**
 * Onboarding step scaffold (DESIGN_SYSTEM.md §8.15): [LbFlowHeader] with step text and
 * [LbStepProgressIndicator]; scrolling body; pinned, content-sized bottom area with an optional
 * secondary text button ("Later") above the primary button (min 56 dp, label wraps). The body is
 * inset by the bottom area's measured height.
 *
 * Legal steps pass no [secondaryLabel] (not skippable).
 *
 * @param stepText "Step 2 of 7" / "Schritt 2 von 7" (also the progress description).
 * @param trailingActions Night toggle + emergency pill (emergency is never locked away).
 * @param primaryModifier / [secondaryModifier] applied to the buttons (e.g. test tags for E2E).
 */
@Composable
public fun LbOnboardingScaffold(
    stepText: String,
    currentStep: Int,
    totalSteps: Int,
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    primaryEnabled: Boolean = true,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    backContentDescription: String? = null,
    trailingActions: @Composable () -> Unit = {},
    primaryModifier: Modifier = Modifier,
    secondaryModifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            LbFlowHeader(
                title = stepText,
                onBack = onBack,
                backContentDescription = backContentDescription,
                trailingActions = trailingActions,
                progress = { LbStepProgressIndicator(currentStep, totalSteps, stepText) },
            )
        },
        bottomBar = {
            LbPinnedBottomBar {
                if (secondaryLabel != null && onSecondary != null) {
                    LbTextButton(secondaryLabel, onClick = onSecondary, modifier = secondaryModifier.fillMaxWidth())
                }
                LbPrimaryButton(primaryLabel, onClick = onPrimary, modifier = primaryModifier, enabled = primaryEnabled)
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(PaddingValues(horizontal = LbSpacing.s4, vertical = LbSpacing.s4)),
            verticalArrangement = Arrangement.spacedBy(LbSpacing.s4),
        ) {
            content()
        }
    }
}

@Preview
@Composable
private fun OnboardingPreview() {
    LbPreviewThemes {
        Box(Modifier.height(480.dp)) {
            LbOnboardingScaffold(
                stepText = "Step 2 of 7",
                currentStep = 2,
                totalSteps = 7,
                primaryLabel = "I understand",
                onPrimary = {},
                onBack = {},
                backContentDescription = "Back",
                trailingActions = { LbEmergencyAction("Emergency", "Emergency information", onClick = {}) },
            ) {
                Text("Little Bloom helps you keep track of feedings.", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
