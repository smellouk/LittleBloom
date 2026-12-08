package io.github.smellouk.littlebloom.feature.learn

import com.dropbox.differ.SimpleImageComparator
import com.github.takahirom.roborazzi.RoborazziOptions
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LB_SMALL_DEVICE_QUALIFIERS
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotLocale
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.feature.legal.ScreenshotFixtures
import org.junit.Test

class LearnScreenshotTest : LbScreenshotTest() {
    private fun state() =
        LearnUiState(
            content =
                LearnContent.parse(
                    ScreenshotFixtures.sharedResource(
                        "files/resources/laryngomalacia/${ScreenshotFixtures.language.tag}.json",
                    ),
                ),
        )

    @Test
    fun learn() =
        captureThemed("learn/resources", padding = 0) {
            LearnScreen(state(), {}, {}, {})
        }

    @Test
    fun learn_largeGerman() =
        captureThemed(
            "learn/resources_small",
            locales = listOf(LbScreenshotLocale.DE),
            fontScales = listOf(2f),
            device = LB_SMALL_DEVICE_QUALIFIERS,
            padding = 0,
        ) { LearnScreen(state(), {}, {}, {}) }

    @Test
    fun learn_largeResourceRow() =
        captureThemed(
            "learn/resource_row_small",
            locales = listOf(LbScreenshotLocale.DE),
            fontScales = listOf(2f),
            device = LB_SMALL_DEVICE_QUALIFIERS,
            padding = 0,
        ) {
            LearnResourceRow(
                state()
                    .content!!
                    .sections
                    .first()
                    .items[1],
                1,
                onClick = {},
            )
        }

    @Test
    fun learn_confirm() =
        captureThemed(
            "learn/confirm",
            padding = 0,
            fontScales = listOf(1f, 2f),
            // The sheet scrim blends with different rounding on Linux and macOS.
            options =
                RoborazziOptions(
                    compareOptions =
                        RoborazziOptions.CompareOptions(
                            imageComparator = SimpleImageComparator(maxDistance = 0.01f),
                        ),
                ),
        ) {
            val state = state()
            LearnScreen(
                state.copy(
                    pending =
                        state.content!!
                            .sections
                            .first()
                            .items
                            .first(),
                ),
                {},
                {},
                {},
            )
        }
}
