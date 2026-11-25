package io.github.smellouk.littlebloom.android

import io.github.smellouk.littlebloom.core.domain.common.BuildInfo
import org.koin.core.module.Module
import org.koin.dsl.module

val buildInfoModule: Module =
    module {
        single {
            BuildInfo(
                versionName = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE,
                flavor = BuildConfig.FLAVOR,
                hasCrashReporting = BuildConfig.HAS_CRASH_REPORTING,
                isDebug = BuildConfig.DEBUG,
                platform = BuildInfo.Platform.ANDROID,
            )
        }
    }
