package io.github.smellouk.littlebloom.core.platform

/** Keeps only characters a dialer understands (digits, leading +, * and #). */
internal fun sanitizePhoneNumber(number: String): String {
    val trimmed = number.trim()
    val body = trimmed.filter { it in '0'..'9' || it == '*' || it == '#' }
    return if (trimmed.startsWith("+") && body.isNotEmpty()) "+$body" else body
}
