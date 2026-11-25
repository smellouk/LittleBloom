package io.github.smellouk.littlebloom.core.platform

import io.github.smellouk.littlebloom.core.domain.platform.ScreenSecurity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds the "secure screen" setting; MainActivity collects [secure] and toggles
 * `WindowManager.LayoutParams.FLAG_SECURE` accordingly.
 */
public class AndroidScreenSecurity : ScreenSecurity {
    private val state = MutableStateFlow(false)

    public val secure: StateFlow<Boolean> = state.asStateFlow()

    override fun setSecure(enabled: Boolean) {
        state.value = enabled
    }
}
