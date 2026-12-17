package io.github.smellouk.littlebloom.android

import io.github.smellouk.littlebloom.core.domain.repository.SettingsRepository
import io.github.smellouk.littlebloom.core.platform.reminder.RunningTimerCard
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

val timerCardModule: Module =
    module {
        single<RunningTimerCard> {
            val settings = get<SettingsRepository>()
            TimerCard(
                androidContext(),
                animations = { settings.currentSettings.animationsEnabled },
                theme = { settings.currentSettings.themeFor(it) },
            )
        }
    }
