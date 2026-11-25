package io.github.smellouk.littlebloom.core.designsystem

import io.github.smellouk.littlebloom.core.designsystem.catalog.LbColorSampler
import io.github.smellouk.littlebloom.core.designsystem.catalog.LbTypeSampler
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotLocale
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import org.junit.Test

class ThemeScreenshotTest : LbScreenshotTest() {
    @Test
    fun colors() = captureThemed("theme/colors", locales = EN) { LbColorSampler() }

    @Test
    fun typography() = captureThemed("theme/typography", locales = EN) { LbTypeSampler() }
}

internal val EN = listOf(LbScreenshotLocale.EN)
