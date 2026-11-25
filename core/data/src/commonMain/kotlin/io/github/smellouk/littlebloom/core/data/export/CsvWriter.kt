package io.github.smellouk.littlebloom.core.data.export

/**
 * One UTF-8 CSV file (with BOM so Excel detects the encoding, CRLF line ends per RFC 4180).
 * Several sections are written one after another, each introduced by a one-cell title row and
 * separated by an empty line:
 *
 * ```
 * Little Bloom — not a medical device
 * Period,2026-01-01 – 2026-01-31
 *
 * Feeding
 * Date,Start,End,…
 * 2026-01-15,10:00,10:20,…
 *
 * Diapers
 * …
 * ```
 */
internal object CsvWriter {
    private const val BOM = "\uFEFF"
    private const val EOL = "\r\n"

    fun write(
        strings: ReportStrings,
        period: String,
        tables: List<ReportTable>,
    ): String =
        buildString {
            append(BOM)
            appendRow(listOf(strings.disclaimerLine))
            appendRow(listOf(strings.periodLabel, period))
            tables.forEach { table ->
                append(EOL)
                appendRow(listOf(table.title))
                appendRow(table.columns)
                table.rows.forEach { appendRow(it) }
            }
        }

    private fun StringBuilder.appendRow(cells: List<String>) {
        cells.forEachIndexed { i, cell ->
            if (i > 0) append(',')
            append(escape(cell))
        }
        append(EOL)
    }

    internal fun escape(value: String): String {
        // Free text starting with a formula character would be executed by spreadsheet apps.
        val safe = if (value.isNotEmpty() && value[0] in "=+-@\t\r") "'$value" else value
        val needsQuotes = safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' || it == ';' }
        return if (needsQuotes) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
    }
}
