package io.github.smellouk.littlebloom.feature.babies

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LB_SMALL_DEVICE_QUALIFIERS
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotLocale
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTest
import io.github.smellouk.littlebloom.core.designsystem.screenshot.LbScreenshotTheme
import io.github.smellouk.littlebloom.core.designsystem.screenshot.captureThemed
import io.github.smellouk.littlebloom.core.model.BabyColor
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.OnboardingStep
import io.github.smellouk.littlebloom.core.model.StartPage
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.testing.aBaby
import io.github.smellouk.littlebloom.core.testing.aSecondBaby
import io.github.smellouk.littlebloom.feature.backup.ExportBaby
import io.github.smellouk.littlebloom.feature.backup.ExportScreen
import io.github.smellouk.littlebloom.feature.backup.ExportUiState
import io.github.smellouk.littlebloom.feature.feeding.FeedingFixtures
import io.github.smellouk.littlebloom.feature.feeding.FeedingScreen
import io.github.smellouk.littlebloom.feature.feeding.RunningFeedingUi
import io.github.smellouk.littlebloom.feature.home.AgeUnit
import io.github.smellouk.littlebloom.feature.home.BabyAge
import io.github.smellouk.littlebloom.feature.home.HomeFixtures
import io.github.smellouk.littlebloom.feature.home.HomeRunningUi
import io.github.smellouk.littlebloom.feature.home.HomeScreen
import io.github.smellouk.littlebloom.feature.home.RunningFeedingBars
import io.github.smellouk.littlebloom.feature.legal.ScreenshotFixtures
import io.github.smellouk.littlebloom.feature.onboarding.OnboardingScreen
import io.github.smellouk.littlebloom.feature.onboarding.OnboardingUiState
import io.github.smellouk.littlebloom.feature.settings.BabyProfileFormState
import io.github.smellouk.littlebloom.feature.settings.BabyProfileScreen
import io.github.smellouk.littlebloom.feature.settings.BabyProfileUiState
import io.github.smellouk.littlebloom.feature.settings.ReminderSummary
import io.github.smellouk.littlebloom.feature.settings.SettingsNavigation
import io.github.smellouk.littlebloom.feature.settings.SettingsScreen
import io.github.smellouk.littlebloom.feature.settings.SettingsUiState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Multiple babies (PRD FR-25, SCREENS.md §2b, §10a): Light, Night, EN/DE, 100 % and 200 %. */
class BabiesScreenshotTest : LbScreenshotTest() {
    private val themes = listOf(LbScreenshotTheme.Light, LbScreenshotTheme.Night)
    private val scales = listOf(1f, 2f)
    private val today = LocalDate(2026, 11, 25)

    private val mila =
        BabyItemUi("mila", "Mila", "M", BabyColor.LAVENDER, BabyAge(5, AgeUnit.WEEKS))
    private val leo =
        BabyItemUi(
            "leo",
            "Leo",
            "L",
            BabyColor.PEACH,
            BabyAge(5, AgeUnit.WEEKS),
            feedingElapsed = 2.minutes + 5.seconds,
        )

    private val twins = BabySwitcherUiState(babies = listOf(mila, leo), activeId = "mila")
    private val triplets =
        BabySwitcherUiState(
            babies =
                listOf(
                    mila.copy(feedingElapsed = 7.minutes + 42.seconds),
                    leo,
                    BabyItemUi("ida", "Ida", "I", BabyColor.MINT, BabyAge(5, AgeUnit.WEEKS), sleeping = true),
                ),
            activeId = "mila",
        )

    @Composable
    private fun WithSwitcher(
        state: BabySwitcherUiState,
        content: @Composable () -> Unit,
    ) {
        ProvideBabySwitcher(BabySwitcherHandle(state) {}, content = content)
    }

    private fun running(
        side: BreastSide?,
        total: kotlin.time.Duration,
    ) = RunningFeedingUi(
        id = "r",
        startedAt = LocalTime(13, 55),
        total = total,
        left = total,
        right = 0.minutes,
        side = side,
        paused = false,
        longRunning = false,
    )

    private val homeTwinsTandem =
        HomeFixtures.typical.copy(
            running = running(BreastSide.LEFT, 7.minutes + 42.seconds),
        )

    /** Home with the app-wide bar of the other baby's feed, as the navigation host lays them out. */
    @Composable
    private fun HomeWithBar() {
        Column {
            Box(Modifier.weight(1f)) { HomeScreen(homeTwinsTandem, onAction = {}) }
            RunningFeedingBars(
                listOf(HomeRunningUi("leo", "Leo", running(BreastSide.RIGHT, 2.minutes + 5.seconds))),
            ) {}
        }
    }

    @Test
    fun home_twinsTandemFeeding() =
        captureThemed("babies/home_twins_tandem", themes = themes, fontScales = scales, padding = 0) {
            WithSwitcher(twins) { HomeWithBar() }
        }

    @Test
    fun home_twins_smallDeviceDe() =
        captureThemed(
            "babies/home_twins_small",
            themes = listOf(LbScreenshotTheme.Light),
            locales = listOf(LbScreenshotLocale.DE),
            fontScales = listOf(2f),
            padding = 0,
            device = LB_SMALL_DEVICE_QUALIFIERS,
        ) {
            WithSwitcher(twins) { HomeWithBar() }
        }

    @Test
    fun switcherSheet() =
        captureThemed("babies/switcher_sheet", themes = themes, fontScales = scales, padding = 0) {
            BabySwitcherContent(triplets, onAction = {})
        }

    @Test
    fun feeding_tabHeaderWithBaby() =
        captureThemed("babies/feeding_header", themes = themes, fontScales = scales, padding = 0) {
            WithSwitcher(twins) { FeedingScreen(FeedingFixtures.idle, onAction = {}) }
        }

    private val babiesState =
        BabiesUiState(
            loading = false,
            shown = listOf(mila, leo.copy(feedingElapsed = null)),
            archived = listOf(BabyItemUi("ida", "Ida", "I", BabyColor.MINT, BabyAge(2, AgeUnit.MONTHS))),
            activeId = "mila",
        )

    @Test
    fun settingsBabies() =
        captureThemed("babies/settings_babies", themes = themes, fontScales = scales, padding = 0) {
            BabiesScreen(babiesState, onAction = {})
        }

    @Test
    fun settings_withTwins() =
        captureThemed("babies/settings_twins", themes = themes, padding = 0) {
            SettingsScreen(
                SettingsUiState(
                    baby = aBaby(),
                    babies = listOf(aBaby(), aSecondBaby()),
                    themeMode = ThemeMode.SYSTEM,
                    startPage = StartPage.HOME,
                    reminderSummary = ReminderSummary.ON,
                    versionName = "0.1.0",
                    versionCode = 100,
                    flavor = "foss",
                    language = ScreenshotFixtures.language,
                ),
                onAction = {},
                navigation = SettingsNavigation(),
            )
        }

    @Test
    fun addBabyForm_withColour() =
        captureThemed("babies/add_baby", themes = themes, fontScales = scales, padding = 0) {
            BabyProfileScreen(
                BabyProfileUiState(
                    form =
                        BabyProfileFormState(
                            name = "Ida",
                            birthDate = LocalDate(2026, 10, 20),
                            color = BabyColor.MINT,
                        ),
                    today = today,
                    language = ScreenshotFixtures.language,
                    isNew = true,
                    showColor = true,
                    isLoading = false,
                ),
                onAction = {},
                onBack = {},
                onEmergency = {},
            )
        }

    @Test
    fun onboarding_nextBaby() =
        captureThemed("babies/onboarding_next_baby", themes = themes, fontScales = scales, padding = 0) {
            OnboardingScreen(
                OnboardingUiState(
                    step = OnboardingStep.BABY_PROFILE,
                    today = today,
                    language = ScreenshotFixtures.language,
                    isLoading = false,
                    addedBabies = listOf("Mila"),
                    profile = BabyProfileFormState(color = BabyColor.PEACH),
                ),
                onAction = {},
                onEmergency = {},
                onReadDocument = {},
                onLink = {},
            )
        }

    @Test
    fun export_chooseBaby() =
        captureThemed("babies/export_choose_baby", themes = listOf(LbScreenshotTheme.Light), padding = 0) {
            ExportScreen(
                ExportUiState(
                    from = LocalDate(2026, 11, 12),
                    to = today,
                    babies =
                        listOf(
                            ExportBaby("mila", "Mila", BabyColor.LAVENDER),
                            ExportBaby("leo", "Leo", BabyColor.PEACH),
                        ),
                    babyId = "leo",
                ),
                onAction = {},
                onBack = {},
                onEmergency = {},
            )
        }
}
