package io.github.smellouk.littlebloom.feature.feeding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.smellouk.littlebloom.core.designsystem.component.LbSheetHeader
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.feeding_common_close
import io.github.smellouk.littlebloom.resources.home_start_feeding
import io.github.smellouk.littlebloom.resources.home_start_feeding_baby
import io.github.smellouk.littlebloom.testTagsAsResourceIds
import org.jetbrains.compose.resources.stringResource

/** Modal sheet wrapper; the content is [FeedingStartContent]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FeedingStartSheet(
    babyName: String?,
    lastFinishedSide: BreastSide?,
    onStart: (BreastSide) -> Unit,
    onDismiss: () -> Unit,
    onBottle: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        // Sheets render in their own window; expose test tags there too (Maestro).
        modifier = Modifier.testTagsAsResourceIds(),
    ) {
        FeedingStartContent(babyName, lastFinishedSide, onStart, onClose = onDismiss, onBottle = onBottle)
    }
}

/** Left or right: a tap starts the timer at once. [babyName] is null with a single baby. */
@Composable
internal fun FeedingStartContent(
    babyName: String?,
    lastFinishedSide: BreastSide?,
    onStart: (BreastSide) -> Unit,
    onClose: () -> Unit,
    onBottle: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = LbSpacing.s6),
        verticalArrangement = Arrangement.spacedBy(LbSpacing.s3),
    ) {
        LbSheetHeader(
            title =
                babyName?.let { stringResource(Res.string.home_start_feeding_baby, it) }
                    ?: stringResource(Res.string.home_start_feeding),
            closeContentDescription = stringResource(Res.string.feeding_common_close),
            onClose = onClose,
        )
        FeedingStartRow(lastFinishedSide, onStart, Modifier.padding(horizontal = LbSpacing.s4))
        BottleButton(onBottle, Modifier.padding(horizontal = LbSpacing.s4))
    }
}
