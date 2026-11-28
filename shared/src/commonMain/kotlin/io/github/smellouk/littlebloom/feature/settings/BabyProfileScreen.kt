package io.github.smellouk.littlebloom.feature.settings

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import io.github.smellouk.littlebloom.core.designsystem.component.LbLoadingState
import io.github.smellouk.littlebloom.core.designsystem.component.LbPinnedBottomBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbPrimaryButton
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.navigation.MainScreenScaffold
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.common_save
import io.github.smellouk.littlebloom.resources.profile_add_title
import io.github.smellouk.littlebloom.resources.profile_title
import org.jetbrains.compose.resources.stringResource

/** Settings → Baby profile / Add baby: the shared profile fields with a pinned Save button. */
@Composable
fun BabyProfileScreen(
    state: BabyProfileUiState,
    onAction: (BabyProfileAction) -> Unit,
    onBack: () -> Unit,
    onEmergency: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MainScreenScaffold(
        title = stringResource(if (state.isNew) Res.string.profile_add_title else Res.string.profile_title),
        onEmergency = onEmergency,
        onBack = onBack,
        modifier = modifier,
        bottomBar = {
            LbPinnedBottomBar {
                LbPrimaryButton(
                    stringResource(Res.string.common_save),
                    onClick = { onAction(BabyProfileAction.Save) },
                    enabled = !state.isLoading && !state.isSaving,
                    modifier = Modifier.testTag("profile_save"),
                )
            }
        },
    ) { padding ->
        if (state.isLoading) LbLoadingState(Modifier.padding(padding))
        if (!state.isLoading) {
            BabyProfileFields(
                form = state.form,
                today = state.today,
                language = state.language,
                onChange = { onAction(BabyProfileAction.Update(it)) },
                showColor = state.showColor,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(LbSpacing.s4),
            )
        }
    }
}
