package io.github.smellouk.littlebloom.core.testing

import io.github.smellouk.littlebloom.core.domain.common.DispatcherProvider
import io.github.smellouk.littlebloom.core.domain.common.TimeZoneProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.datetime.TimeZone

/** Time zone provider whose zone tests can change (e.g. to simulate a time-zone change). */
class TestTimeZoneProvider(
    var zone: TimeZone = TimeZone.of("Europe/Berlin"),
) : TimeZoneProvider {
    override fun current(): TimeZone = zone
}

/** Uses one dispatcher for main/io/default, e.g. the test's `StandardTestDispatcher`. */
class TestDispatcherProvider(
    dispatcher: CoroutineDispatcher = StandardTestDispatcher(),
) : DispatcherProvider {
    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}
