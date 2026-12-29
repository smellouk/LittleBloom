package io.github.smellouk.littlebloom.di

import io.github.smellouk.littlebloom.core.domain.baby.ActiveBabyProvider
import io.github.smellouk.littlebloom.core.domain.baby.BabyManager
import io.github.smellouk.littlebloom.core.domain.common.BuildInfo
import io.github.smellouk.littlebloom.core.domain.common.DispatcherProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import io.github.smellouk.littlebloom.core.domain.feeding.FeedingSessionUseCases
import io.github.smellouk.littlebloom.core.domain.feeding.ObserveFeedingHistory
import io.github.smellouk.littlebloom.core.domain.feeding.ObserveFeedingOverview
import io.github.smellouk.littlebloom.core.domain.legal.RequiredConsentsUseCase
import io.github.smellouk.littlebloom.core.domain.reminder.ReminderActions
import io.github.smellouk.littlebloom.core.domain.reminder.ReminderCoordinator
import io.github.smellouk.littlebloom.core.domain.sleep.SleepSessionUseCases
import io.github.smellouk.littlebloom.core.domain.summary.DayWidget
import io.github.smellouk.littlebloom.core.domain.summary.ObserveDailySummary
import io.github.smellouk.littlebloom.core.domain.summary.ObserveWeeklyOverview
import io.github.smellouk.littlebloom.core.domain.whatsnew.WhatsNewUseCase
import io.github.smellouk.littlebloom.generated.BundledContentInfo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.datetime.TimeZone
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.Clock

internal val AppScope = named("appScope")

/** Time, threading and app-wide scope. The only place allowed to touch system time/dispatchers. */
internal val environmentModule =
    module {
        single<Clock> { Clock.System }
        single<TimeZoneProvider> { TimeZoneProvider { TimeZone.currentSystemDefault() } }
        single<DispatcherProvider> {
            object : DispatcherProvider {
                override val main: CoroutineDispatcher = Dispatchers.Main
                override val io: CoroutineDispatcher = Dispatchers.IO
                override val default: CoroutineDispatcher = Dispatchers.Default
            }
        }
        single<CoroutineScope>(AppScope) { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    }

internal val domainModule =
    module {
        single {
            ReminderCoordinator(
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(),
                get(AppScope),
                get(),
                getOrNull(),
            )
        } bind ReminderActions::class
        single { ActiveBabyProvider(get(), get()) }
        single { BabyManager(get(), get(), get()) }
        single { FeedingSessionUseCases(get(), get(), get()) }
        single { SleepSessionUseCases(get(), get(), get()) }
        factory { ObserveDailySummary(get(), get(), get(), get(), get(), get()) }
        single { DayWidget(get(), get(), get(), get(), get(), get()) }
        factory { ObserveWeeklyOverview(get(), get(), get(), get(), get(), get()) }
        factory { ObserveFeedingHistory(get(), get(), get()) }
        factory { ObserveFeedingOverview(get(), get(), get()) }
        single { RequiredConsentsUseCase(BundledContentInfo.legalVersions, get(), get()) }
        single { WhatsNewUseCase(get<BuildInfo>().versionCode, BundledContentInfo.whatsNewVersionCodes, get()) }
    }
