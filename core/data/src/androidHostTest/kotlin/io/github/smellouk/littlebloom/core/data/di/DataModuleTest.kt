package io.github.smellouk.littlebloom.core.data.di

import android.content.Context
import io.github.smellouk.littlebloom.core.data.export.ReportStringsProvider
import io.github.smellouk.littlebloom.core.domain.common.BuildInfo
import io.github.smellouk.littlebloom.core.domain.common.DispatcherProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.test.verify.verify
import kotlin.test.Test
import kotlin.time.Clock

class DataModuleTest {
    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun dataModule_withAppProvidedTypes_resolvesAllDefinitions() {
        dataModule.verify(
            extraTypes =
                listOf(
                    Context::class,
                    Clock::class,
                    TimeZoneProvider::class,
                    DispatcherProvider::class,
                    BuildInfo::class,
                    ReportStringsProvider::class,
                    String::class,
                    Int::class,
                ),
        )
    }
}
