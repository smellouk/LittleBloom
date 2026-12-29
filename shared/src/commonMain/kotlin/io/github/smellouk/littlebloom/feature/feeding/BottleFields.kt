package io.github.smellouk.littlebloom.feature.feeding

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import io.github.smellouk.littlebloom.LocalMeasurementSystem
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipOption
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipSet
import io.github.smellouk.littlebloom.core.designsystem.component.LbSecondaryButton
import io.github.smellouk.littlebloom.core.designsystem.component.LbTextField
import io.github.smellouk.littlebloom.core.designsystem.theme.LbSpacing
import io.github.smellouk.littlebloom.core.model.Bottle
import io.github.smellouk.littlebloom.core.model.BottleUnit
import io.github.smellouk.littlebloom.core.model.MilkType
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.bottle_amount
import io.github.smellouk.littlebloom.resources.bottle_expressed
import io.github.smellouk.littlebloom.resources.bottle_formula
import io.github.smellouk.littlebloom.resources.bottle_log
import io.github.smellouk.littlebloom.resources.bottle_milk
import io.github.smellouk.littlebloom.resources.bottle_mixed
import io.github.smellouk.littlebloom.resources.bottle_ml
import io.github.smellouk.littlebloom.resources.bottle_name
import io.github.smellouk.littlebloom.resources.bottle_oz
import io.github.smellouk.littlebloom.resources.bottle_repeat
import io.github.smellouk.littlebloom.resources.c_decimal_separator
import io.github.smellouk.littlebloom.resources.units_bottle_total
import org.jetbrains.compose.resources.stringResource
import kotlin.math.round

@Composable
internal fun BottleButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    LbSecondaryButton(stringResource(Res.string.bottle_log), onClick, modifier.testTag("feeding_log_bottle"))
}

/**
 * "Log a bottle", with a one-tap repeat of [lastBottle] beside it once a bottle was recorded. The
 * button names what it will log.
 */
@Composable
internal fun BottleActions(
    lastBottle: Bottle?,
    onBottle: () -> Unit,
    onRepeat: (Bottle) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (lastBottle == null) {
        BottleButton(onBottle, modifier)
        return
    }
    val repeat = stringResource(Res.string.bottle_repeat, bottleDetails(lastBottle))
    AdaptivePair(
        texts = listOf(stringResource(Res.string.bottle_log), repeat).map { it to MaterialTheme.typography.labelLarge },
        chrome = LbSpacing.s6 * 2,
        modifier = modifier,
        first = { BottleButton(onBottle, it) },
        second = { RepeatBottleButton(lastBottle, onRepeat, it) },
    )
}

@Composable
internal fun RepeatBottleButton(bottle: Bottle, onRepeat: (Bottle) -> Unit, modifier: Modifier = Modifier) {
    LbSecondaryButton(
        stringResource(Res.string.bottle_repeat, bottleDetails(bottle)),
        { onRepeat(bottle) },
        modifier.testTag(FeedingTestTags.REPEAT_BOTTLE),
    )
}

@Composable
internal fun BottleFields(state: FeedingEditUiState, onAction: (FeedingEditAction) -> Unit) {
    LbTextField(
        value = state.amount,
        onValueChange = { onAction(FeedingEditAction.AmountChanged(it)) },
        label = stringResource(Res.string.bottle_amount),
        keyboardType = KeyboardType.Decimal,
        modifier = Modifier.testTag("feeding_bottle_amount"),
    )
    LbChipSet(
        options = BottleUnit.entries.map { LbChipOption(it, unitText(it)) },
        selected = setOf(state.unit),
        onToggle = { onAction(FeedingEditAction.UnitChanged(it)) },
    )
    Text(stringResource(Res.string.bottle_milk), style = MaterialTheme.typography.titleMedium)
    LbChipSet(
        options = MilkType.entries.map { LbChipOption(it, milkText(it)) },
        selected = setOfNotNull(state.milk),
        onToggle = { onAction(FeedingEditAction.MilkChanged(it)) },
    )
}

@Composable
private fun unitText(unit: BottleUnit): String =
    stringResource(if (unit == BottleUnit.ML) Res.string.bottle_ml else Res.string.bottle_oz)

@Composable
internal fun milkText(milk: MilkType): String =
    stringResource(
        when (milk) {
            MilkType.FORMULA -> Res.string.bottle_formula
            MilkType.EXPRESSED -> Res.string.bottle_expressed
            MilkType.MIXED -> Res.string.bottle_mixed
        },
    )

@Composable
private fun numberText(value: Double): String =
    value.toString().removeSuffix(".0").replace(".", stringResource(Res.string.c_decimal_separator))

@Composable
internal fun bottleTotalText(ml: Double): String =
    LocalMeasurementSystem.current.bottleUnit.let { unit ->
        stringResource(
            Res.string.units_bottle_total,
            numberText(round(ml / unit.mlPerUnit * 100) / 100),
            unitText(unit),
        )
    }

/** "240 mL" in the chosen unit. */
@Composable
internal fun volumeText(ml: Double): String {
    val unit = LocalMeasurementSystem.current.bottleUnit
    return "${numberText(round(ml / unit.mlPerUnit * 100) / 100)} ${unitText(unit)}"
}

@Composable
internal fun bottleText(bottle: Bottle): String =
    "${stringResource(Res.string.bottle_name)} · ${bottleDetails(bottle)}"

/** "90 mL · Formula". */
@Composable
private fun bottleDetails(bottle: Bottle): String {
    val unit = LocalMeasurementSystem.current.bottleUnit
    val amount = if (bottle.unit == unit) bottle.amount else round(bottle.milliliters / unit.mlPerUnit * 100) / 100
    return listOfNotNull(
        "${numberText(amount)} ${unitText(unit)}",
        bottle.milk?.let { milkText(it) },
    ).joinToString(" · ")
}
