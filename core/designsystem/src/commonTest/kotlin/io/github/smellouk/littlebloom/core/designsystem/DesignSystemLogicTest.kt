package io.github.smellouk.littlebloom.core.designsystem

import assertk.assertThat
import assertk.assertions.isEqualTo
import io.github.smellouk.littlebloom.core.designsystem.component.formatTimer
import io.github.smellouk.littlebloom.core.designsystem.component.illustrationVariant
import io.github.smellouk.littlebloom.core.designsystem.theme.LbResolvedTheme
import io.github.smellouk.littlebloom.core.designsystem.theme.resolveTheme
import io.github.smellouk.littlebloom.core.model.ThemeMode
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class DesignSystemLogicTest {
    @Test
    fun formatTimer_underOneHour_usesMinutesSeconds() {
        assertThat(formatTimer(12.minutes + 7.seconds)).isEqualTo("12:07")
        assertThat(formatTimer(0.seconds)).isEqualTo("0:00")
    }

    @Test
    fun formatTimer_fromOneHour_usesHoursMinutesSeconds() {
        assertThat(formatTimer(1.hours + 5.minutes + 12.seconds)).isEqualTo("1:05:12")
    }

    @Test
    fun formatTimer_negative_clampsToZero() {
        assertThat(formatTimer((-5).seconds)).isEqualTo("0:00")
    }

    @Test
    fun resolveTheme_system_followsPlatformDark() {
        assertThat(resolveTheme(ThemeMode.SYSTEM, systemDark = false)).isEqualTo(LbResolvedTheme.Light)
        assertThat(resolveTheme(ThemeMode.SYSTEM, systemDark = true)).isEqualTo(LbResolvedTheme.Dark)
    }

    @Test
    fun resolveTheme_explicitModes_ignorePlatform() {
        assertThat(resolveTheme(ThemeMode.LIGHT, systemDark = true)).isEqualTo(LbResolvedTheme.Light)
        assertThat(resolveTheme(ThemeMode.DARK, systemDark = false)).isEqualTo(LbResolvedTheme.Dark)
        assertThat(resolveTheme(ThemeMode.NIGHT, systemDark = false)).isEqualTo(LbResolvedTheme.Night)
    }

    @Test
    fun resolveTheme_nightSchedule_winsOverMode() {
        assertThat(
            resolveTheme(ThemeMode.LIGHT, systemDark = false, nightScheduleActive = true),
        ).isEqualTo(LbResolvedTheme.Night)
    }

    @Test
    fun illustrationVariant_followsResolvedAppTheme() {
        assertThat(illustrationVariant(LbResolvedTheme.Light, "l", "d", "n")).isEqualTo("l")
        assertThat(illustrationVariant(LbResolvedTheme.Dark, "l", "d", "n")).isEqualTo("d")
        assertThat(illustrationVariant(LbResolvedTheme.Night, "l", "d", "n")).isEqualTo("n")
    }
}
