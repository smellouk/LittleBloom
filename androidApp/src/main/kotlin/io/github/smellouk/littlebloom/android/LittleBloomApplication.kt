package io.github.smellouk.littlebloom.android

import android.app.Application
import android.content.res.Configuration
import io.github.smellouk.littlebloom.core.platform.androidPlatformModule
import io.github.smellouk.littlebloom.core.platform.reminder.AndroidReminderNotifier
import io.github.smellouk.littlebloom.di.AppStartup
import io.github.smellouk.littlebloom.di.initKoin
import org.koin.android.ext.koin.androidContext

class LittleBloomApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val koin =
            initKoin(platformModules = listOf(androidPlatformModule, flavorModule, buildInfoModule, timerCardModule)) {
                androidContext(this@LittleBloomApplication)
            }.koin
        // Create channels up front so parents can adjust them in system settings before the first
        // reminder, and so their names follow a language change.
        koin.get<AndroidReminderNotifier>().ensureChannels()
        AppStartup.run()
        DayWidgetUpdates.observe(this)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        DayWidgetUpdates.redraw(this)
    }
}
