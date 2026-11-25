package io.github.smellouk.littlebloom.core.domain.common

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.datetime.TimeZone

/** Injected so tests control time zones. Never call TimeZone.currentSystemDefault() elsewhere. */
public fun interface TimeZoneProvider {
    public fun current(): TimeZone
}

/** Injected so tests control dispatchers. Never reference Dispatchers.* outside DI. */
public interface DispatcherProvider {
    public val main: CoroutineDispatcher
    public val io: CoroutineDispatcher
    public val default: CoroutineDispatcher
}

/** Static information about the running build, provided per platform/flavor. */
public data class BuildInfo(
    val versionName: String,
    val versionCode: Int,
    val flavor: String,
    val hasCrashReporting: Boolean,
    val isDebug: Boolean,
    val platform: Platform,
    val sourceCodeUrl: String = "https://github.com/smellouk/littlebloom",
) {
    public enum class Platform { ANDROID, IOS }
}
