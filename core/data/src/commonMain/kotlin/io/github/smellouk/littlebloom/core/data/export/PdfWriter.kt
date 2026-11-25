package io.github.smellouk.littlebloom.core.data.export

import kotlinx.io.Buffer
import kotlinx.io.readByteArray

/**
 * Minimal hand-written PDF 1.4 (A4 landscape) so both platforms produce identical output from
 * common code. Uses the built-in Courier fonts with WinAnsiEncoding: monospaced glyphs make
 * column layout exact without font metrics. Covers Latin-1 plus common punctuation (German
 * umlauts, ß, €, dashes, quotes); other characters print as "?".
 */
internal object PdfWriter {
    private const val PAGE_WIDTH = 842
    private const val PAGE_HEIGHT = 595
    private const val MARGIN = 36
    private const val BODY_SIZE = 8
    private const val HEADER_SIZE = 10
    private const val CHAR_WIDTH_PER_PT = 0.6 // Courier: 600/1000 em
    private const val LINE = 10.5
    private const val GAP = 2
    private const val MIN_COL = 6
    private const val MAX_NATURAL_COL = 48
    private const val TITLE_HEIGHT = 18.0
    private const val HEADER_RULE_GAP = 3.0

    private val bodyCharWidth = BODY_SIZE * CHAR_WIDTH_PER_PT
    private val maxChars = ((PAGE_WIDTH - 2 * MARGIN) / bodyCharWidth).toInt()

    fun write(
        strings: ReportStrings,
        period: String,
        tables: List<ReportTable>,
    ): ByteArray {
        val layout = Layout(strings, period)
        tables.forEach { layout.table(it) }
        return assemble(layout.finish())
    }

    private class Layout(
        private val strings: ReportStrings,
        private val period: String,
    ) {
        private val pages = mutableListOf<StringBuilder>()
        private lateinit var page: StringBuilder
        private var y = 0.0

        init {
            newPage()
        }

        fun finish(): List<String> = pages.map { it.toString() }

        private fun newPage() {
            page = StringBuilder()
            pages += page
            val top = (PAGE_HEIGHT - MARGIN).toDouble()
            text(MARGIN.toDouble(), top - HEADER_SIZE, strings.disclaimerLine, bold = true, size = HEADER_SIZE)
            val pageText = "${strings.pageLabel} ${pages.size}"
            val pageX = PAGE_WIDTH - MARGIN - pageText.length * HEADER_SIZE * CHAR_WIDTH_PER_PT
            text(pageX, top - HEADER_SIZE, pageText, bold = false, size = HEADER_SIZE)
            text(
                MARGIN.toDouble(),
                top - HEADER_SIZE - 14,
                "${strings.reportTitle} · ${strings.periodLabel}: $period",
                bold = false,
                size = BODY_SIZE + 1,
            )
            rule(top - HEADER_SIZE - 20)
            y = bodyTop()
        }

        private fun bodyTop(): Double = PAGE_HEIGHT - MARGIN - HEADER_SIZE - 26.0

        private fun ensureSpace(height: Double) {
            if (y - height < MARGIN) newPage()
        }

        fun table(table: ReportTable) {
            val widths = columnWidths(table)
            val header = wrapRow(table.columns, widths)
            ensureSpace(TITLE_HEIGHT + LINE * (header.size + 2) + HEADER_RULE_GAP)
            title(table.title)
            if (table.rows.isEmpty()) {
                y -= LINE
                text(MARGIN.toDouble(), y, strings.noEntries, bold = false, size = BODY_SIZE)
                y -= LINE
                return
            }
            headerRow(header, widths)
            val continuationHeight = TITLE_HEIGHT + LINE * header.size + HEADER_RULE_GAP
            val pageBodyHeight = bodyTop() - MARGIN - continuationHeight
            table.rows.forEach { row ->
                val lines = wrapRow(row, widths)
                // Keep a row on one page when it fits on a page at all; otherwise split it by line.
                val rowHeight = LINE * lines.size
                if (rowHeight <= pageBodyHeight &&
                    y - rowHeight < MARGIN
                ) {
                    continueOnNewPage(table.title, header, widths)
                }
                lines.forEach { line ->
                    if (y - LINE < MARGIN) continueOnNewPage(table.title, header, widths)
                    y -= LINE
                    cells(line, widths, bold = false)
                }
            }
            y -= LINE
        }

        private fun continueOnNewPage(
            title: String,
            header: List<List<String>>,
            widths: List<Int>,
        ) {
            newPage()
            title(title)
            headerRow(header, widths)
        }

        private fun title(value: String) {
            y -= TITLE_HEIGHT - 4.0
            text(MARGIN.toDouble(), y, value, bold = true, size = HEADER_SIZE)
            y -= 4.0
        }

        private fun headerRow(
            lines: List<List<String>>,
            widths: List<Int>,
        ) {
            lines.forEach { line ->
                y -= LINE
                cells(line, widths, bold = true)
            }
            rule(y - HEADER_RULE_GAP)
            y -= HEADER_RULE_GAP
        }

        private fun cells(
            line: List<String>,
            widths: List<Int>,
            bold: Boolean,
        ) {
            var x = MARGIN.toDouble()
            line.forEachIndexed { i, cell ->
                if (cell.isNotEmpty()) text(x, y, cell, bold, BODY_SIZE)
                x += (widths[i] + GAP) * bodyCharWidth
            }
        }

        private fun text(
            x: Double,
            y: Double,
            value: String,
            bold: Boolean,
            size: Int,
        ) {
            page
                .append("BT /")
                .append(if (bold) "F2 " else "F1 ")
                .append(size)
                .append(" Tf ")
                .append(num(x))
                .append(' ')
                .append(num(y))
                .append(" Td (")
                .append(encode(value))
                .append(") Tj ET\n")
        }

        private fun rule(y: Double) {
            page
                .append("0.5 w ")
                .append(MARGIN)
                .append(' ')
                .append(num(y))
                .append(" m ")
                .append(PAGE_WIDTH - MARGIN)
                .append(' ')
                .append(num(y))
                .append(" l S\n")
        }
    }

    internal fun columnWidths(table: ReportTable): List<Int> {
        val count = table.columns.size
        val widths =
            MutableList(count) { i ->
                val longest = (table.rows.map { it.getOrElse(i) { "" } } + table.columns[i]).maxOf { it.length }
                longest.coerceIn(MIN_COL, MAX_NATURAL_COL)
            }
        val available = maxChars - GAP * (count - 1)
        while (widths.sum() > available) {
            val widest = widths.indices.maxBy { widths[it] }
            if (widths[widest] <= MIN_COL) break
            widths[widest]--
        }
        return widths
    }

    /** Wraps each cell to its column width; returns the row as lines of cells. */
    private fun wrapRow(
        cells: List<String>,
        widths: List<Int>,
    ): List<List<String>> {
        val wrapped = widths.indices.map { i -> wrap(cells.getOrElse(i) { "" }, widths[i]) }
        val height = wrapped.maxOf { it.size }
        return List(height) { line -> wrapped.map { it.getOrElse(line) { "" } } }
    }

    internal fun wrap(
        value: String,
        width: Int,
    ): List<String> {
        val words =
            value
                .replace('\r', ' ')
                .replace('\n', ' ')
                .replace('\t', ' ')
                .split(' ')
                .filter { it.isNotEmpty() }
        if (words.isEmpty()) return listOf("")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        words.forEach { word ->
            var rest = word
            while (rest.isNotEmpty()) {
                val space = if (current.isEmpty()) 0 else 1
                if (current.length + space + rest.length <= width) {
                    if (space == 1) current.append(' ')
                    current.append(rest)
                    rest = ""
                } else if (current.isEmpty()) {
                    lines += rest.take(width)
                    rest = rest.drop(width)
                } else {
                    lines += current.toString()
                    current = StringBuilder()
                }
            }
        }
        if (current.isNotEmpty()) lines += current.toString()
        return lines
    }

    /** PDF string literal body in WinAnsiEncoding; non-ASCII bytes as octal escapes. */
    internal fun encode(value: String): String =
        buildString {
            value.forEach { ch ->
                val code = winAnsi(ch)
                when {
                    code == '('.code || code == ')'.code || code == '\\'.code -> append('\\').append(code.toChar())
                    code in 0x20..0x7E -> append(code.toChar())
                    else -> append('\\').append(code.toString(8).padStart(3, '0'))
                }
            }
        }

    private fun winAnsi(ch: Char): Int {
        val c = ch.code
        return when {
            c in 0x20..0x7E || c in 0xA0..0xFF -> c
            else -> WIN_ANSI_EXTRA[ch] ?: if (ch.isWhitespace()) ' '.code else '?'.code
        }
    }

    private val WIN_ANSI_EXTRA: Map<Char, Int> =
        mapOf(
            '€' to 0x80,
            '‚' to 0x82,
            'ƒ' to 0x83,
            '„' to 0x84,
            '…' to 0x85,
            '†' to 0x86,
            '‡' to 0x87,
            'ˆ' to 0x88,
            '‰' to 0x89,
            'Š' to 0x8A,
            '‹' to 0x8B,
            'Œ' to 0x8C,
            'Ž' to 0x8E,
            '‘' to 0x91,
            '’' to 0x92,
            '“' to 0x93,
            '”' to 0x94,
            '•' to 0x95,
            '–' to 0x96,
            '—' to 0x97,
            '˜' to 0x98,
            '™' to 0x99,
            'š' to 0x9A,
            '›' to 0x9B,
            'œ' to 0x9C,
            'ž' to 0x9E,
            'Ÿ' to 0x9F,
        )

    private fun num(value: Double): String {
        val hundredths = kotlin.math.round(value * 100).toLong()
        val whole = hundredths / 100
        val frac = kotlin.math.abs(hundredths % 100)
        return if (frac == 0L) whole.toString() else "$whole.${frac.toString().padStart(2, '0')}"
    }

    private fun assemble(pageContents: List<String>): ByteArray {
        val out = Buffer()
        val offsets = mutableListOf<Long>()

        fun ascii(s: String) {
            s.forEach { out.writeByte(it.code.toByte()) }
        }

        fun obj(body: String) {
            offsets += out.size
            ascii("${offsets.size} 0 obj\n$body\nendobj\n")
        }

        ascii("%PDF-1.4\n%âãÏÓ\n")
        val firstPage = 5
        val kids = pageContents.indices.joinToString(" ") { "${firstPage + it * 2} 0 R" }
        obj("<< /Type /Catalog /Pages 2 0 R >>")
        obj("<< /Type /Pages /Kids [$kids] /Count ${pageContents.size} >>")
        obj("<< /Type /Font /Subtype /Type1 /BaseFont /Courier /Encoding /WinAnsiEncoding >>")
        obj("<< /Type /Font /Subtype /Type1 /BaseFont /Courier-Bold /Encoding /WinAnsiEncoding >>")
        pageContents.forEachIndexed { i, content ->
            obj(
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PAGE_WIDTH $PAGE_HEIGHT] " +
                    "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents ${firstPage + i * 2 + 1} 0 R >>",
            )
            obj("<< /Length ${content.length} >>\nstream\n${content}endstream")
        }
        val xref = out.size
        ascii("xref\n0 ${offsets.size + 1}\n0000000000 65535 f \n")
        offsets.forEach { ascii("${it.toString().padStart(10, '0')} 00000 n \n") }
        ascii("trailer\n<< /Size ${offsets.size + 1} /Root 1 0 R >>\nstartxref\n$xref\n%%EOF\n")
        return out.readByteArray()
    }
}
