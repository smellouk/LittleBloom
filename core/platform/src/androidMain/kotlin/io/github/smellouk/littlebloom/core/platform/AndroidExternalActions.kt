package io.github.smellouk.littlebloom.core.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import io.github.smellouk.littlebloom.core.domain.platform.ExternalActions

/** Dialer and browser. Never `ACTION_CALL`: the parent always confirms the call in the dialer. */
public class AndroidExternalActions(
    private val context: Context,
) : ExternalActions {
    override fun dial(number: String) {
        val digits = sanitizePhoneNumber(number)
        if (digits.isEmpty()) return
        start(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", digits, null)))
    }

    override fun openUrl(url: String) {
        val uri = Uri.parse(url)
        if (uri.scheme?.lowercase() !in ALLOWED_URL_SCHEMES) return
        start(Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE))
    }

    private fun start(intent: Intent) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            // No dialer/browser (e.g. tablet without telephony): nothing sensible to do.
        }
    }

    private companion object {
        val ALLOWED_URL_SCHEMES = setOf("https", "http", "mailto")
    }
}
