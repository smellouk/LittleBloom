package io.github.smellouk.littlebloom.core.domain.platform

/**
 * Hides app content from screenshots, screen recording and the recent-apps preview
 * (Android `FLAG_SECURE`). Driven by a user setting; off by default. No-op where unsupported.
 */
public interface ScreenSecurity {
    public fun setSecure(enabled: Boolean)
}
