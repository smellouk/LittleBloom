package io.github.smellouk.littlebloom.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.text.intl.Locale
import io.github.smellouk.littlebloom.feature.legal.AppLanguage
import io.github.smellouk.littlebloom.resources.Res
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One release in the bundled `files/whatsnew/<lang>.json`. */
@Serializable
internal data class WhatsNewEntry(
    val versionCode: Int,
    val versionName: String,
    val date: String = "",
    val items: List<String> = emptyList(),
)

/** What the Home card shows: the newest version name and the items of every unseen version. */
data class WhatsNewCardUi(
    val versionName: String,
    val items: List<String>,
)

private val whatsNewJson = Json { ignoreUnknownKeys = true }

internal fun parseWhatsNew(text: String): List<WhatsNewEntry> = whatsNewJson.decodeFromString(text)

/** Builds the card for [versionCodes] (newest first), or null when none has an entry. */
internal fun whatsNewCard(
    entries: List<WhatsNewEntry>,
    versionCodes: List<Int>,
): WhatsNewCardUi? {
    val shown = versionCodes.mapNotNull { code -> entries.firstOrNull { it.versionCode == code } }
    if (shown.isEmpty()) return null
    return WhatsNewCardUi(shown.first().versionName, shown.flatMap { it.items })
}

/** Loads the bundled entries for the UI language once. */
@Composable
internal fun rememberWhatsNewEntries(): List<WhatsNewEntry> {
    val language = AppLanguage.fromTag(Locale.current.language).tag
    val entries by produceState(emptyList<WhatsNewEntry>(), language) {
        value =
            runCatching {
                parseWhatsNew(
                    Res.readBytes("files/whatsnew/$language.json").decodeToString(),
                )
            }.getOrDefault(emptyList())
    }
    return entries
}

/** Splits "Welcome to Little Bloom! Track feeds…" into a short title and the rest. */
internal fun splitWhatsNewItem(item: String): Pair<String, String> {
    val end = item.indexOfFirst { it == '!' || it == '.' }
    if (end <= 0 || end >= item.lastIndex) return item.trimEnd('.') to ""
    return item.substring(0, end + 1).trimEnd('.') to item.substring(end + 1).trim()
}
