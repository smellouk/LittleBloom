package io.github.smellouk.littlebloom.core.platform

import android.app.Application
import android.content.Intent
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AndroidExternalActionsTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val actions = AndroidExternalActions(context)

    @Test
    fun dial_number_opensDialerWithoutCalling() {
        actions.dial("+49 (0) 112-3")

        val started = shadowOf(context).nextStartedActivity
        assertThat(started.action).isEqualTo(Intent.ACTION_DIAL)
        assertThat(started.data.toString()).isEqualTo("tel:%2B4901123")
    }

    @Test
    fun dial_emergencyNumber_isPreFilled() {
        actions.dial("112")

        assertThat(shadowOf(context).nextStartedActivity.data?.schemeSpecificPart).isEqualTo("112")
    }

    @Test
    fun openUrl_https_opensBrowser() {
        actions.openUrl("https://dontkillmyapp.com")

        val started = shadowOf(context).nextStartedActivity
        assertThat(started.action).isEqualTo(Intent.ACTION_VIEW)
        assertThat(started.data.toString()).isEqualTo("https://dontkillmyapp.com")
    }

    @Test
    fun openUrl_unsupportedScheme_isIgnored() {
        actions.openUrl("javascript:alert(1)")

        assertThat(shadowOf(context).nextStartedActivity).isNull()
    }
}
