package io.github.smellouk.littlebloom.feature.growth.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.c_date_long
import io.github.smellouk.littlebloom.resources.c_date_short
import io.github.smellouk.littlebloom.resources.c_date_weekday
import io.github.smellouk.littlebloom.resources.c_decimal_separator
import io.github.smellouk.littlebloom.resources.c_duration_hm
import io.github.smellouk.littlebloom.resources.c_duration_m
import io.github.smellouk.littlebloom.resources.c_months_short
import io.github.smellouk.littlebloom.resources.c_today
import io.github.smellouk.littlebloom.resources.c_weekdays_short
import io.github.smellouk.littlebloom.resources.c_yesterday
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.time.Duration

/**
 * Locale-aware formatting (DESIGN_SYSTEM.md §9.3) driven by the feature's EN/DE string resources,
 * so screenshots and the app always agree on the language.
 */
@Immutable
internal class LbFormats(
    private val months: List<String>,
    private val weekdays: List<String>,
    private val decimalSeparator: String,
    private val dateShortPattern: String,
    private val dateLongPattern: String,
    private val weekdayPattern: String,
    private val durationHmPattern: String,
    private val durationMPattern: String,
    private val todayLabel: String,
    private val yesterdayLabel: String,
) {
    fun time(time: LocalTime): String = "${time.hour.pad2()}:${time.minute.pad2()}"

    /** "25 Nov" / "25. Nov." */
    fun dateShort(date: LocalDate): String = fill(dateShortPattern, date.day.toString(), month(date))

    /** "25 Nov 2026" / "25. Nov. 2026" */
    fun dateLong(
        date: LocalDate,
    ): String = fill(dateLongPattern, date.day.toString(), month(date), date.year.toString())

    /** "Mon" / "Mo." */
    fun weekdayShort(date: LocalDate): String = weekdays[date.dayOfWeek.ordinal]

    /** "Today", "Yesterday" or "Mon, 23 Nov". */
    fun dayHeader(
        date: LocalDate,
        today: LocalDate,
    ): String =
        when (date) {
            today -> todayLabel
            today.minus(1, DateTimeUnit.DAY) -> yesterdayLabel
            else -> fill(weekdayPattern, weekdayShort(date), dateShort(date))
        }

    /** "1 h 05 min" / "1 Std. 05 Min." or "42 min" / "42 Min." (rounded down to minutes). */
    fun duration(duration: Duration): String {
        val minutes = duration.inWholeMinutes.coerceAtLeast(0)
        val h = minutes / 60
        val m = minutes % 60
        return if (h ==
            0L
        ) {
            fill(durationMPattern, m.toString())
        } else {
            fill(durationHmPattern, h.toString(), m.toInt().pad2())
        }
    }

    /** [value] / 10^[decimals] with the locale's decimal separator, e.g. (4210, 3, 2) → "4,21". */
    fun decimal(
        value: Int,
        scaleDigits: Int,
        decimals: Int,
    ): String {
        var divisor = 1
        repeat(scaleDigits) { divisor *= 10 }
        var keep = 1
        repeat(scaleDigits - decimals) { keep *= 10 }
        val rounded = (abs(value) + keep / 2) / keep
        var fractionDivisor = 1
        repeat(decimals) { fractionDivisor *= 10 }
        val whole = rounded / fractionDivisor
        val fraction = rounded % fractionDivisor
        val sign = if (value < 0) "-" else ""
        return if (decimals == 0) {
            "$sign$whole"
        } else {
            "$sign$whole$decimalSeparator${fraction.toString().padStart(decimals, '0')}"
        }
    }

    private fun month(date: LocalDate): String = months[date.month.ordinal]

    companion object {
        /** Fixed English values for tests and previews that run without resources. */
        val English: LbFormats =
            LbFormats(
                months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"),
                weekdays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
                decimalSeparator = ".",
                dateShortPattern = "%1\$s %2\$s",
                dateLongPattern = "%1\$s %2\$s %3\$s",
                weekdayPattern = "%1\$s, %2\$s",
                durationHmPattern = "%1\$s h %2\$s min",
                durationMPattern = "%1\$s min",
                todayLabel = "Today",
                yesterdayLabel = "Yesterday",
            )
    }
}

@Composable
internal fun rememberLbFormats(): LbFormats {
    val months = stringArrayResource(Res.array.c_months_short)
    val weekdays = stringArrayResource(Res.array.c_weekdays_short)
    val separator = stringResource(Res.string.c_decimal_separator)
    val dateShort = stringResource(Res.string.c_date_short)
    val dateLong = stringResource(Res.string.c_date_long)
    val weekday = stringResource(Res.string.c_date_weekday)
    val hm = stringResource(Res.string.c_duration_hm)
    val m = stringResource(Res.string.c_duration_m)
    val today = stringResource(Res.string.c_today)
    val yesterday = stringResource(Res.string.c_yesterday)
    return remember(months, weekdays, separator, dateShort, dateLong, weekday, hm, m, today, yesterday) {
        LbFormats(months, weekdays, separator, dateShort, dateLong, weekday, hm, m, today, yesterday)
    }
}

/** Replaces `%1$s`, `%2$s`, … (and `%1$d`) in [template]. */
internal fun fill(
    template: String,
    vararg args: String,
): String {
    var result = template
    args.forEachIndexed { i, arg ->
        result = result.replace("%${i + 1}\$s", arg).replace("%${i + 1}\$d", arg)
    }
    return result
}

private fun Int.pad2(): String = toString().padStart(2, '0')

/**
 * Parses a user-typed decimal ("4,21", "4.21", "54") into an integer of the base unit, e.g.
 * kg → g with [scaleDigits] 3. Returns null for anything that isn't a plain non-negative number.
 */
internal fun parseScaled(
    input: String,
    scaleDigits: Int,
): Int? {
    val text = input.normalizedDecimal()
    if (text.isEmpty() || !DECIMAL.matches(text)) return null
    val parts = text.split('.')
    val whole = parts[0].ifEmpty { "0" }
    val fraction = parts.getOrElse(1) { "" }
    if (fraction.length > scaleDigits || whole.length > MAX_WHOLE_DIGITS) return null
    val digits = whole + fraction.padEnd(scaleDigits, '0')
    return digits.toIntOrNull()
}

private val DECIMAL = Regex("""\d*\.?\d*""")
private const val MAX_WHOLE_DIGITS = 6

internal fun String.normalizedDecimal(): String =
    buildString {
        for (c in this@normalizedDecimal.trim()) {
            append(if (c == ',' || c == '٫') '.' else c.digitToIntOrNull()?.digitToChar() ?: c)
        }
    }
