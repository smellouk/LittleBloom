package io.github.smellouk.littlebloom.feature.growth.common

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class FormatsTest {
    @Test
    fun localizedKeyboards() {
        assertEquals(4210, parseScaled("٤٫٢١", 3))
        assertEquals(4210, parseScaled("۴٫۲۱", 3))
        assertEquals(4210, parseScaled("4,21", 3))
    }

    private val f = LbFormats.English

    @Test
    fun parseScaled_acceptsCommaAndDot() {
        assertThat(parseScaled("4,21", 3)).isEqualTo(4_210)
        assertThat(parseScaled("4.21", 3)).isEqualTo(4_210)
        assertThat(parseScaled(" 54 ", 1)).isEqualTo(540)
        assertThat(parseScaled("54,5", 1)).isEqualTo(545)
        assertThat(parseScaled("3450", 0)).isEqualTo(3_450)
    }

    @Test
    fun parseScaled_rejectsGarbageAndTooManyDecimals() {
        assertThat(parseScaled("", 3)).isNull()
        assertThat(parseScaled("4kg", 3)).isNull()
        assertThat(parseScaled("-4", 3)).isNull()
        assertThat(parseScaled("4,2,1", 3)).isNull()
        assertThat(parseScaled("54,55", 1)).isNull()
    }

    @Test
    fun decimal_roundsAndUsesSeparator() {
        assertThat(f.decimal(4_210, 3, 2)).isEqualTo("4.21")
        assertThat(f.decimal(4_215, 3, 2)).isEqualTo("4.22")
        assertThat(f.decimal(540, 1, 0)).isEqualTo("54")
        assertThat(f.decimal(545, 1, 1)).isEqualTo("54.5")
    }

    @Test
    fun duration_formatsHoursAndMinutes() {
        assertThat(f.duration(42.minutes)).isEqualTo("42 min")
        assertThat(f.duration(1.hours + 5.minutes)).isEqualTo("1 h 05 min")
    }

    @Test
    fun dayHeader_todayYesterdayOrDate() {
        val today = LocalDate(2026, 11, 25)
        assertThat(f.dayHeader(today, today)).isEqualTo("Today")
        assertThat(f.dayHeader(LocalDate(2026, 11, 24), today)).isEqualTo("Yesterday")
        assertThat(f.dayHeader(LocalDate(2026, 11, 23), today)).isEqualTo("Mon, 23 Nov")
    }

    @Test
    fun fill_replacesPositionalArguments() {
        assertThat(fill("%2\$s since %1\$s", "a", "b")).isEqualTo("b since a")
    }
}
