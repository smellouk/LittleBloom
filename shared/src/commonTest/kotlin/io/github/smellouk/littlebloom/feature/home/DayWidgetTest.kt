package io.github.smellouk.littlebloom.feature.home

import io.github.smellouk.littlebloom.core.domain.summary.DayWidget
import io.github.smellouk.littlebloom.core.domain.summary.LastFeed
import io.github.smellouk.littlebloom.core.model.BabyTheme
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.OnboardingStep
import io.github.smellouk.littlebloom.core.model.ThemeMode
import io.github.smellouk.littlebloom.core.model.VisualDesign
import io.github.smellouk.littlebloom.core.testing.FixtureBabyId
import io.github.smellouk.littlebloom.core.testing.SecondBabyId
import io.github.smellouk.littlebloom.core.testing.aBaby
import io.github.smellouk.littlebloom.feature.feeding.TeamBEnv
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class DayWidgetTest {
    @Test
    fun directActionsRespectTheDisplayedBabyAndLiveSessions() =
        runTest {
            val env = TeamBEnv(backgroundScope)
            val day = env.newWidget()
            val id = FixtureBabyId.value
            day.start(id, "right")
            assertNull(day.observe().first())
            env.settings.update { it.copy(onboardingStep = OnboardingStep.DONE) }
            day.start("another-baby", "left")
            assertFalse(day.observe().first()!!.feeding)
            day.start(id, "right")
            day.start(id, "right")
            assertEquals(
                BreastSide.RIGHT,
                env.feedings.current
                    .single()
                    .activeSide,
            )
            day.start(id, "sleep")
            assertFalse(day.observe().first()!!.sleeping)
            env.feedingSession.stop(FixtureBabyId)
            day.start(id, "sleep")
            day.start(id, "sleep")
            env.clock.advanceBy(5.minutes)
            val snapshot = day.observe().first()!!
            assertEquals(1, snapshot.feeds)
            assertTrue(snapshot.sleeping)
            assertEquals(5L, snapshot.sleepMinutes)
        }

    @Test
    fun start_feedWhileAsleep_endsTheSleep() =
        runTest {
            val env = TeamBEnv(backgroundScope)
            val widget = env.newWidget()
            env.settings.update { it.copy(onboardingStep = OnboardingStep.DONE) }
            widget.start(FixtureBabyId.value, "sleep")
            env.clock.advanceBy(5.minutes)

            widget.start(FixtureBabyId.value, "left")

            val day = widget.observe().first()!!
            assertTrue(day.feeding)
            assertFalse(day.sleeping)
            assertEquals(5L, day.sleepMinutes)
        }

    @Test
    fun observe_animations_followSettings() =
        runTest {
            val env = TeamBEnv(backgroundScope)
            val widget = env.newWidget()
            env.settings.update { it.copy(onboardingStep = OnboardingStep.DONE) }
            assertTrue(widget.observe().first()!!.animations)

            env.settings.update { it.copy(animationsEnabled = false) }

            assertFalse(widget.observe().first()!!.animations)
        }

    @Test
    fun observe_babyName_onlyWithSeveralBabies() =
        runTest {
            val env = TeamBEnv(backgroundScope)
            val widget = env.newWidget()
            env.settings.update { it.copy(onboardingStep = OnboardingStep.DONE) }
            assertNull(widget.observe().first()!!.babyName)

            env.babies.save(aBaby(id = SecondBabyId, name = "Leo"))

            assertEquals(env.activeBaby.activeBaby()!!.name, widget.observe().first()!!.babyName)
        }

    @Test
    fun control_feed_switchesSidePausesResumesAndStops() =
        runTest {
            val env = TeamBEnv(backgroundScope)
            val widget = env.widget()
            val id = FixtureBabyId.value
            widget.start(id, "left")
            val session =
                widget
                    .timer()!!
                    .sessionId.value

            env.clock.advanceBy(2.minutes)
            widget.control(id, session, "right")
            assertEquals(BreastSide.RIGHT, widget.timer()!!.side)
            env.clock.advanceBy(3.minutes)
            widget.control(id, session, "pause")
            env.clock.advanceBy(10.minutes)
            assertEquals(5.minutes, widget.timer()!!.pausedDuration)
            widget.control(id, session, "resume")
            assertNull(widget.timer()!!.pausedDuration)
            assertEquals(env.clock.now() - 5.minutes, widget.timer()!!.timerStart)
            widget.control(id, session, "stop")

            assertNull(widget.timer())
            val saved = env.feedings.current.single()
            assertEquals(2.minutes, saved.leftDuration)
            assertEquals(3.minutes, saved.rightDuration)
        }

    @Test
    fun control_sleep_pausesResumesAndStops() =
        runTest {
            val env = TeamBEnv(backgroundScope)
            val widget = env.widget()
            val id = FixtureBabyId.value
            widget.start(id, "sleep")
            val session =
                widget
                    .timer()!!
                    .sessionId.value

            env.clock.advanceBy(4.minutes)
            widget.control(id, session, "pause")
            env.clock.advanceBy(10.minutes)
            assertEquals(4.minutes, widget.timer()!!.pausedDuration)
            widget.control(id, session, "resume")
            env.clock.advanceBy(1.minutes)
            widget.control(id, session, "stop")

            val day = widget.observe().first()!!
            assertNull(day.timer)
            assertEquals(5L, day.sleepMinutes)
        }

    @Test
    fun control_staleSession_changesNothing() =
        runTest {
            val env = TeamBEnv(backgroundScope)
            val widget = env.widget()
            widget.start(FixtureBabyId.value, "left")
            val before = widget.timer()

            listOf("right", "pause", "stop").forEach { widget.control(FixtureBabyId.value, "old-session", it) }

            assertEquals(before, widget.timer())
        }

    @Test
    fun observe_lastFeed_isTheNewestFinishedOfTheLastDay() =
        runTest {
            val env = TeamBEnv(backgroundScope)
            val widget = env.widget()
            val startedAt = env.clock.now()
            widget.start(FixtureBabyId.value, "left")
            assertNull(widget.observe().first()!!.lastFeed)
            env.clock.advanceBy(5.minutes)
            env.feedingSession.stop(FixtureBabyId)

            assertEquals(LastFeed(startedAt, BreastSide.LEFT), widget.observe().first()!!.lastFeed)

            env.clock.advanceBy(24.hours)
            assertNull(widget.observe().first()!!.lastFeed)
        }

    @Test
    fun observe_theme_followsTheBaby() =
        runTest {
            val env = TeamBEnv(backgroundScope)
            val widget = env.widget()
            val theme = BabyTheme(VisualDesign.PEARL_POOL, ThemeMode.NIGHT)

            env.settings.update { it.copy(babyThemes = mapOf(FixtureBabyId to theme)) }

            assertEquals(theme, widget.observe().first()!!.theme)
        }

    private suspend fun TeamBEnv.widget(): DayWidget {
        settings.update { it.copy(onboardingStep = OnboardingStep.DONE) }
        return newWidget()
    }

    private fun TeamBEnv.newWidget() =
        DayWidget(activeBaby, dailySummary, feedingSession, sleepSession, settings, clock)

    private suspend fun DayWidget.timer() = observe().first()!!.timer
}
