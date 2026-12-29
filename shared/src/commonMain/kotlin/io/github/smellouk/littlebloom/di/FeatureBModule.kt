package io.github.smellouk.littlebloom.di

import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.platform.PendingAppIntent
import io.github.smellouk.littlebloom.feature.babies.BabySwitcherViewModel
import io.github.smellouk.littlebloom.feature.diaper.DiaperEditViewModel
import io.github.smellouk.littlebloom.feature.diaper.DiaperHistoryViewModel
import io.github.smellouk.littlebloom.feature.diaper.DiaperLogViewModel
import io.github.smellouk.littlebloom.feature.feeding.FeedingBarViewModel
import io.github.smellouk.littlebloom.feature.feeding.FeedingEditViewModel
import io.github.smellouk.littlebloom.feature.feeding.FeedingHistoryViewModel
import io.github.smellouk.littlebloom.feature.feeding.FeedingOverviewViewModel
import io.github.smellouk.littlebloom.feature.feeding.FeedingViewModel
import io.github.smellouk.littlebloom.feature.feeding.RunningFeedingNotificationSync
import io.github.smellouk.littlebloom.feature.home.HomeViewModel
import io.github.smellouk.littlebloom.feature.reminders.AlarmScreenRequests
import io.github.smellouk.littlebloom.feature.reminders.ReminderAlarmViewModel
import io.github.smellouk.littlebloom.feature.reminders.ReminderSettingsViewModel
import io.github.smellouk.littlebloom.feature.reminders.ReminderStatusProvider
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Adapter: core:platform's hand-over point, exposed to feature code through a feature-owned port. */
internal object PendingAppIntentAlarmRequests : AlarmScreenRequests {
    override val openAlarmScreen: StateFlow<Boolean> get() = PendingAppIntent.openAlarmScreen
    override val deviceLocked: StateFlow<Boolean> get() = PendingAppIntent.deviceLocked
    override val alarmBabyId: StateFlow<String?> get() = PendingAppIntent.alarmBabyId

    override fun alarmScreenClosed() {
        PendingAppIntent.alarmScreenClosed()
    }
}

/** Koin bindings (ViewModels, UI-layer providers) owned by feature team B. */
internal val featureBModule: Module =
    module {
        viewModel { FeedingBarViewModel(get(), get(), get(), get()) }
        single<AlarmScreenRequests> { PendingAppIntentAlarmRequests }
        single { RunningFeedingNotificationSync(get(), get(), get(), get(AppScope), get(), get()) }
        factory { ReminderStatusProvider(get(), get(), get(), get(), get(), get()) }

        viewModel {
            HomeViewModel(
                activeBaby = get(),
                settingsRepository = get(),
                feedingSession = get(),
                feedingRepository = get(),
                sleepSession = get(),
                observeDailySummary = get(),
                reminderStatus = get(),
                observationRepository = get(),
                whatsNew = get(),
                notificationSync = get(),
                clock = get(),
                timeZoneProvider = get(),
            )
        }
        viewModel { FeedingViewModel(get(), get(), get(), get(), get(), get(), get()) }
        viewModel { FeedingHistoryViewModel(get(), get(), get(), get(), get(), get()) }
        viewModel { FeedingOverviewViewModel(get(), get(), get(), get()) }
        viewModel { params ->
            FeedingEditViewModel(
                params.getOrNull<String>(),
                get(),
                get(),
                get(),
                get(),
                get(),
                params.getOrNull<Boolean>() ?: false,
                get<SettingsRepository>()
                    .observeSettings()
                    .value.measurementSystem.bottleUnit,
            )
        }
        viewModel { ReminderSettingsViewModel(get(), get(), get(), get(), get(), get()) }
        viewModel { ReminderAlarmViewModel(get(), get(), get(), get(), get(), get(), get(), get(), get()) }
        viewModel { BabySwitcherViewModel(get(), get(), get(), get(), get()) }
        viewModel { DiaperLogViewModel(get(), get(), get(), get()) }
        viewModel { DiaperHistoryViewModel(get(), get(), get(), get()) }
        viewModel { params -> DiaperEditViewModel(params.getOrNull(), get(), get(), get(), get()) }
    }
