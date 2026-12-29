package io.github.smellouk.littlebloom.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.DarkCovers
import io.github.smellouk.littlebloom.core.designsystem.component.LbEmergencyAction
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavIcons
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavItem
import io.github.smellouk.littlebloom.core.designsystem.component.LbNavigationBar
import io.github.smellouk.littlebloom.core.designsystem.component.LbTopAppBar
import io.github.smellouk.littlebloom.core.designsystem.component.LocalDarkCovers
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.core.model.BabyColor
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.model.VisualDesign
import io.github.smellouk.littlebloom.feature.babies.BabyItemUi
import io.github.smellouk.littlebloom.feature.babies.BabySwitcherAction
import io.github.smellouk.littlebloom.feature.babies.BabySwitcherHandle
import io.github.smellouk.littlebloom.feature.babies.BabySwitcherTags
import io.github.smellouk.littlebloom.feature.babies.BabySwitcherUiState
import io.github.smellouk.littlebloom.feature.babies.ProvideBabySwitcher
import io.github.smellouk.littlebloom.feature.feeding.FeedingAction
import io.github.smellouk.littlebloom.feature.feeding.FeedingScreen
import io.github.smellouk.littlebloom.feature.feeding.FeedingUiState
import io.github.smellouk.littlebloom.feature.home.HomeAction
import io.github.smellouk.littlebloom.feature.home.HomeFixtures
import io.github.smellouk.littlebloom.feature.home.HomeScreen
import io.github.smellouk.littlebloom.feature.settings.SettingsNavigation
import io.github.smellouk.littlebloom.feature.settings.SettingsScreen
import io.github.smellouk.littlebloom.feature.settings.SettingsUiState
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RedesignAccessibilityTest : LbScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun navigation_largeGerman_allTabsHaveNamesTargetsAndSelection() {
        val labels = listOf("Start", "Stillen", "Tagebuch", "Wachstum", "Optionen")
        val icons =
            listOf(LbNavIcons.Home, LbNavIcons.Feeding, LbNavIcons.Symptoms, LbNavIcons.Growth, LbNavIcons.Settings)
        compose.setContent {
            LittleBloomTheme(ThemeMode.NIGHT, reducedMotion = true) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                    var selected by remember { mutableStateOf(0) }
                    Box(Modifier.width(360.dp)) {
                        LbNavigationBar(labels.mapIndexed { i, label -> LbNavItem(i, label, icons[i]) }, selected, {
                            selected =
                                it
                        })
                    }
                }
            }
        }
        labels.forEach { label ->
            val node = compose.onNodeWithContentDescription(label)
            node.assertIsDisplayed().performClick().assertIsSelected()
            val bounds = node.getUnclippedBoundsInRoot()
            assertTrue(bounds.right - bounds.left >= 48.dp && bounds.bottom - bounds.top >= 48.dp)
        }
    }

    @Test
    fun darkCover_feedingInLightMode_lastsUntilTheArtworkScrollsAway() {
        val covers = DarkCovers()
        var design by mutableStateOf(VisualDesign.PEARL_POOL)
        var mode by mutableStateOf(ThemeMode.LIGHT)
        compose.setContent {
            LittleBloomTheme(mode, reducedMotion = true, visualDesign = design) {
                CompositionLocalProvider(LocalDarkCovers provides covers) {
                    Box(
                        Modifier.height(500.dp),
                    ) { FeedingScreen(FeedingUiState(today = LocalDate(2026, 7, 25)), onAction = {}) }
                }
            }
        }
        val page = compose.onNode(hasScrollAction())
        compose.runOnIdle { assertTrue(covers.visible) }

        page.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 1_000f) }
        compose.runOnIdle { assertFalse(covers.visible) }

        page.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, -1_000f) }
        compose.runOnIdle { assertTrue(covers.visible) }

        design = VisualDesign.OTTER_TIDE
        compose.runOnIdle { assertFalse(covers.visible) }

        design = VisualDesign.PEARL_POOL
        mode = ThemeMode.NIGHT
        compose.runOnIdle { assertFalse(covers.visible) }
    }

    @Test
    fun header_longGerman_titleAndEmergencyRemainAccessible() {
        var opens = 0
        val title = "Mehr über Laryngomalazie"
        compose.setContent {
            LittleBloomTheme(ThemeMode.LIGHT, reducedMotion = true) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                    Surface(Modifier.width(360.dp)) {
                        LbTopAppBar(
                            title,
                            emergencyAction = { LbEmergencyAction("Notfall", "Notfallinformationen", { opens++ }) },
                        )
                    }
                }
            }
        }
        compose.onNodeWithText(title).assertIsDisplayed()
        compose.onNodeWithContentDescription("Notfallinformationen").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, opens) }
    }

    @Test
    fun homeHeader_artFadesToSolidAndReturnsWithScroll() {
        compose.setContent {
            LittleBloomTheme(ThemeMode.LIGHT, reducedMotion = true) { HomeScreen(HomeFixtures.typical, {}) }
        }

        fun scrollBy(dp: Int) {
            val pixels = with(compose.density) { dp.dp.toPx() }
            compose.onNode(hasScrollAction()).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, pixels) }
            compose.waitForIdle()
        }

        fun toolbarContrast(): Double {
            val pixels = compose.onRoot().captureToImage().toPixelMap()
            // Sample the artwork below the controls against the solid theme color at the left edge.
            val y = with(compose.density) { 62.dp.roundToPx() }
            val ground = pixels[0, y]
            return (pixels.width / 2 until pixels.width)
                .map { x ->
                    val color = pixels[x, y]
                    (
                        abs(
                            color.red - ground.red,
                        ) + abs(color.green - ground.green) + abs(color.blue - ground.blue)
                    ).toDouble()
                }.average()
        }
        val atTop = toolbarContrast()
        assertTrue(atTop > 0.01)
        scrollBy(32)
        assertTrue(toolbarContrast() in atTop * 0.35..atTop * 0.65)
        scrollBy(180)
        assertTrue(toolbarContrast() < 0.002)
        compose.onNodeWithTag("emergency_button").assertIsDisplayed()
        scrollBy(-212)
        assertEquals(atTop, toolbarContrast(), 0.002)
    }

    @Test
    fun home_headerOpensSingleBabyPicker() {
        val actions = mutableListOf<BabySwitcherAction>()
        val twins =
            BabySwitcherUiState(
                babies =
                    listOf(
                        BabyItemUi("mila", "Mila", "M", BabyColor.LAVENDER, null),
                        BabyItemUi("leo", "Leo", "L", BabyColor.PEACH, null),
                    ),
                activeId = "mila",
            )
        compose.setContent {
            LittleBloomTheme(ThemeMode.LIGHT) {
                ProvideBabySwitcher(BabySwitcherHandle(twins) { actions.add(it) }) {
                    HomeScreen(HomeFixtures.typical.copy(babyName = "Mila"), {})
                }
            }
        }
        compose.onNodeWithText("Mila’s\nday").assertIsDisplayed()
        compose.onNodeWithTag(BabySwitcherTags.CHIP).assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(listOf<BabySwitcherAction>(BabySwitcherAction.Open), actions) }
    }

    @Test
    fun home_activeTimer_exposesSidePauseAndFinish() {
        val actions = mutableListOf<HomeAction>()
        compose.setContent {
            LittleBloomTheme(ThemeMode.LIGHT) {
                HomeScreen(HomeFixtures.feedingRunning, onAction = { actions.add(it) })
            }
        }
        compose.onNodeWithTag("feeding_side_inactive").performScrollTo().performClick()
        compose.onNodeWithTag("feeding_pause_resume").performScrollTo().performClick()
        compose.onNodeWithTag("feeding_stop").performScrollTo().performClick()
        compose.onNodeWithTag("home_quick_weight").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(
                listOf<HomeAction>(
                    HomeAction.Timer(FeedingAction.SelectSide(BreastSide.RIGHT)),
                    HomeAction.Timer(FeedingAction.PauseResume),
                    HomeAction.Timer(FeedingAction.Stop),
                    HomeAction.AddWeight,
                ),
                actions,
            )
        }
    }

    @Test
    fun feeding_detailsAreOptional_andCanBeExpandedAndHidden() {
        compose.setContent {
            LittleBloomTheme(ThemeMode.LIGHT, reducedMotion = true) {
                FeedingScreen(FeedingUiState(today = LocalDate(2026, 11, 28)), {})
            }
        }
        compose.onNodeWithTag("feeding_summary").assertDoesNotExist()
        compose.onNodeWithTag("home_start_left").assertIsDisplayed()
        compose.onNodeWithTag("feeding_summary_toggle").performClick()
        compose.onNodeWithTag("feeding_summary").assertExists()
        compose.onNodeWithTag("feeding_summary_toggle").performScrollTo().performClick()
        compose.onNodeWithTag("feeding_summary").assertDoesNotExist()
    }

    @Test
    fun settings_largeText_lastRowCanScrollIntoViewWhileEmergencyStaysVisible() {
        compose.setContent {
            LittleBloomTheme(ThemeMode.NIGHT, reducedMotion = true) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                    Box(Modifier.width(360.dp)) {
                        SettingsScreen(SettingsUiState(), {}, SettingsNavigation())
                    }
                }
            }
        }
        compose.onNodeWithTag("settings_about").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("emergency_button").assertIsDisplayed()
    }
}
