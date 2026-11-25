package io.github.smellouk.littlebloom.core.platform

import io.github.smellouk.littlebloom.core.domain.platform.ExternalActions
import platform.Foundation.NSURL
import platform.UIKit.UIApplication

/**
 * Dialer and browser via `UIApplication.openURL`. A `tel:` URL always shows the system
 * confirmation before calling. Call from the main thread (UI callbacks).
 */
public class IosExternalActions : ExternalActions {
    override fun dial(number: String) {
        val digits = sanitizePhoneNumber(number)
        if (digits.isEmpty()) return
        // '#' would start a URL fragment; '*' is allowed as-is in tel: URLs.
        open("tel:" + digits.replace("#", "%23"))
    }

    override fun openUrl(url: String) {
        val scheme = url.substringBefore(':', missingDelimiterValue = "").lowercase()
        if (scheme !in ALLOWED_URL_SCHEMES) return
        open(url)
    }

    private fun open(url: String) {
        val nsUrl = NSURL.URLWithString(url) ?: return
        UIApplication.sharedApplication.openURL(nsUrl, options = emptyMap<Any?, Any?>(), completionHandler = null)
    }

    private companion object {
        val ALLOWED_URL_SCHEMES = setOf("https", "http", "mailto")
    }
}
