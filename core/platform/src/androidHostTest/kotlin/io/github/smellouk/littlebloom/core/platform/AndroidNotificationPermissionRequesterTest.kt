package io.github.smellouk.littlebloom.core.platform

import android.Manifest
import android.app.Application
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AndroidNotificationPermissionRequesterTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val requester = AndroidNotificationPermissionRequester(context)
    private val launched = mutableListOf<String>()
    private val launcher: (String) -> Unit = { launched += it }

    @Test
    fun request_notGranted_launchesPromptAndReturnsAnswer() =
        runTest {
            shadowOf(context).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
            requester.attach(launcher)

            val result = async { requester.request() }
            runCurrent()
            assertThat(launched).containsExactly(Manifest.permission.POST_NOTIFICATIONS)

            shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
            requester.onPermissionResult(true)

            assertThat(result.await()).isTrue()
        }

    @Test
    fun request_alreadyGranted_doesNotPrompt() =
        runTest {
            shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
            requester.attach(launcher)

            assertThat(requester.request()).isTrue()
            assertThat(launched).isEmpty()
        }

    @Test
    fun request_noActivityAttached_returnsFalseWithoutPrompt() =
        runTest {
            shadowOf(context).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
            requester.attach(launcher)
            requester.detach(launcher)

            assertThat(requester.request()).isFalse()
            assertThat(launched).isEmpty()
        }
}
