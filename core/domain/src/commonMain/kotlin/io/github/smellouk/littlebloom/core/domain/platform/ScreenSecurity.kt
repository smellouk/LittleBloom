package io.github.smellouk.littlebloom.core.domain.platform

/**
 * Hides app content from the app-switcher preview. Android (`FLAG_SECURE`) also blocks screenshots
 * and screen recording; iOS can only cover the window while the app isn't active. Driven by a user
 * setting; off by default. No-op where unsupported.
 */
public interface ScreenSecurity {
    public fun setSecure(enabled: Boolean)
}
