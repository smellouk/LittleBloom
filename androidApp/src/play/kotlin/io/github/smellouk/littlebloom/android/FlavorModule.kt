package io.github.smellouk.littlebloom.android

import io.github.smellouk.littlebloom.core.domain.platform.CrashReporter
import org.koin.core.module.Module
import org.koin.dsl.module

/** play: Crashlytics, collection off until the user opts in (ADR-0004). */
val flavorModule: Module =
    module {
        single<CrashReporter> { CrashlyticsCrashReporter() }
    }
