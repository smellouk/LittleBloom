package io.github.smellouk.littlebloom.feature.home

import io.github.smellouk.littlebloom.core.domain.summary.DayWidget
import io.github.smellouk.littlebloom.core.model.BreastSide
import io.github.smellouk.littlebloom.core.model.OnboardingStep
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
import kotlin.time.Duration.Companion.minutes

class DayWidgetTest {
    @Test
    fun directActionsRespectTheDisplayedBabyAndLiveSessions() =
        runTest {
            val env = TeamBEnv(backgroundScope)
            val day = DayWidget(env.activeBaby, env.dailySummary, env.feedingSession, env.sleepSession, env.settings)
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
            val widget = DayWidget(env.activeBaby, env.dailySummary, env.feedingSession, env.sleepSession, env.settings)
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
    fun observe_babyName_onlyWithSeveralBabies() =
        runTest {
            val env = TeamBEnv(backgroundScope)
            val widget = DayWidget(env.activeBaby, env.dailySummary, env.feedingSession, env.sleepSession, env.settings)
            env.settings.update { it.copy(onboardingStep = OnboardingStep.DONE) }
            assertNull(widget.observe().first()!!.babyName)

            env.babies.save(aBaby(id = SecondBabyId, name = "Leo"))

            assertEquals(env.activeBaby.activeBaby()!!.name, widget.observe().first()!!.babyName)
        }
}
