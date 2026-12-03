package com.ledger.app.data

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * 账单文件读写：CSV 与 Excel(.xlsx)。
 * xlsx 采用最小可用的 OOXML 结构（inlineStr），不依赖第三方库，Excel / WPS / Numbers 均可打开。
 */
object BillFileIO {

    const val MIME_CSV = "text/csv"
    const val MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    const val MIME_PDF = "application/pdf"

    val HEADER = listOf("日期", "类型", "分类", "标题", "金额", "币种", "第二币种", "第二金额", "折合人民币", "备注")

    fun writeCsv(rows: List<List<String>>, out: OutputStream) {
        val sb = StringBuilder()
        rows.forEach { row ->
            sb.append(row.joinToString(",") { csvCell(it) }).append("\r\n")
        }
        out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
        out.write(sb.toString().toByteArray(Charsets.UTF_8))
        out.flush()
    }

    /** 支付宝导出的 CSV 通常是 GBK，微信/本应用为 UTF-8；先严格试 UTF-8，失败再按 GBK 解 */
    fun decodeText(bytes: ByteArray): String {
        val utf8 = runCatching {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                .decode(java.nio.ByteBuffer.wrap(bytes)).toString()
        }.getOrNull()
        // 有些系统解码器不抛异常而是塞入替换符，出现 � 就按 GBK 再解一次
        if (utf8 != null && !utf8.contains('\uFFFD')) return utf8
        val gbk = String(bytes, java.nio.charset.Charset.forName("GBK"))
        return if (gbk.contains('\uFFFD')) (utf8 ?: gbk) else gbk
    }

    /** 不看文件后缀，按内容判断：xlsx 是 zip（PK 开头），其余按 CSV 读 */
    fun readRows(bytes: ByteArray): List<List<String>> {
        val isZip = bytes.size > 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()
        val head = bytes.take(1024).toByteArray().toString(Charsets.ISO_8859_1)
        return when {
            isZip -> readXlsx(java.io.ByteArrayInputStream(bytes))
            head.contains("%PDF-") -> PdfBillParser.parse(bytes)
            else -> readCsv(java.io.ByteArrayInputStream(bytes))
        }
    }

    private fun csvCell(value: String): String {
        // 防止 CSV 公式注入：以 = + - @ 开头的单元格会在 Excel 里被当成公式执行，前面补一个单引号转成文本。
        val safe = if (value.isNotEmpty() && value[0] in listOf('=', '+', '-', '@', '\t', '\r')) "'$value" else value
        val needsQuote = safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        val escaped = safe.replace("\"", "\"\"")
        return if (needsQuote) "\"$escaped\"" else escaped
    }

    fun writePdf(rows: List<List<String>>, out: OutputStream) {
        val document = android.graphics.pdf.PdfDocument()
        val pageWidth = 842
        val pageHeight = 595
        val margin = 28f
        val widths = floatArrayOf(62f, 34f, 68f, 150f, 50f, 34f, 54f, 54f, 64f, 212f)
        val columns = FloatArray(widths.size)
        var cursor = margin
        widths.forEachIndexed { index, width ->
            columns[index] = cursor
            cursor += width
        }
        val headerPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            textSize = 9.5f
            color = android.graphics.Color.rgb(20, 40, 70)
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val bodyPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            textSize = 8.5f
            color = android.graphics.Color.rgb(40, 48, 60)
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        }
        val titlePaint = android.graphics.Paint().apply {
            isAntiAlias = true
            textSize = 16f
            color = android.graphics.Color.rgb(15, 30, 60)
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val linePaint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.rgb(215, 225, 238)
            strokeWidth = 0.7f
        }
        val bodyLineHeight = 12f
        val headerLineHeight = 12.5f

        fun wrapText(text: String, paint: android.graphics.Paint, width: Float): List<String> {
            if (text.isBlank()) return listOf("")
            val lines = mutableListOf<String>()
            var start = 0
            while (start < text.length) {
                val count = paint.breakText(text, start, text.length, true, width, null)
                val step = if (count <= 0) 1 else count
                lines += text.substring(start, start + step)
                start += step
            }
            return lines
        }

        val headerLines = rows.firstOrNull()?.mapIndexed { index, value ->
            wrapText(value, headerPaint, widths[index] - 6f)
        } ?: emptyList()
        val headerHeight = (headerLines.maxOfOrNull { it.size } ?: 1) * headerLineHeight + 8f

        var pageIndex = 1
        var page = document.startPage(
            android.graphics.pdf.PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex).create()
        )
        var canvas = page.canvas
        fun startPage() {
            canvas.drawColor(android.graphics.Color.WHITE)
            canvas.drawText("账单明细", margin, 32f, titlePaint)
            var y = 54f
            headerLines.forEachIndexed { columnIndex, lines ->
                lines.forEachIndexed { lineIndex, line ->
                    canvas.drawText(line, columns[columnIndex], y + lineIndex * headerLineHeight, headerPaint)
                }
            }
            y += headerHeight
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        }
        startPage()
        var y = 54f + headerHeight + 8f

        rows.drop(1).forEach { row ->
            val cellLines = row.indices.map { index ->
                wrapText(row.getOrElse(index) { "" }, bodyPaint, widths[index] - 6f)
            }
            val lineCount = maxOf(1, cellLines.maxOfOrNull { it.size } ?: 1)
            val rowHeight = lineCount * bodyLineHeight + 5f
            if (y + rowHeight > pageHeight - 26f) {
                canvas.drawText("第 $pageIndex 页", pageWidth - margin - 50f, pageHeight - 14f, bodyPaint)
                document.finishPage(page)
                pageIndex++
                page = document.startPage(
                    android.graphics.pdf.PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex).create()
                )
                canvas = page.canvas
                startPage()
                y = 54f + headerHeight + 8f
            }
            cellLines.forEachIndexed { columnIndex, lines ->
                lines.forEachIndexed { lineIndex, line ->
                    canvas.drawText(line, columns[columnIndex], y + lineIndex * bodyLineHeight, bodyPaint)
                }
            }
            y += rowHeight
        }
        canvas.drawText("第 $pageIndex 页", pageWidth - margin - 50f, pageHeight - 14f, bodyPaint)
        document.finishPage(page)
        try {
            document.writeTo(out)
            out.flush()
        } finally {
            document.close()
        }
    }

    fun writeXlsx(rows: List<List<String>>, out: OutputStream) {
        ZipOutputStream(out).use { zip ->
            fun entry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            entry("[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>""")
            entry("_rels/.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>""")
            entry("xl/workbook.xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
<sheets><sheet name="账单" sheetId="1" r:id="rId1"/></sheets>
</workbook>""")
            entry("xl/_rels/workbook.xml.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>""")
            entry("xl/worksheets/sheet1.xml", buildSheet(rows))
        }
        out.flush()
    }

    private fun buildSheet(rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><cols>""")
        val columnCount = rows.maxOfOrNull { it.size } ?: 0
        for (c in 0 until columnCount) {
            val maxChars = rows.maxOfOrNull { row ->
                row.getOrNull(c)?.let { value ->
                    value.fold(0) { total, ch -> total + if (ch.code > 255) 2 else 1 }
                } ?: 0
            } ?: 0
            val width = (maxChars + 3).coerceIn(10, 120)
            sb.append("<col min=\"${c + 1}\" max=\"${c + 1}\" width=\"$width\" customWidth=\"1\"/>")
        }
        sb.append("</cols><sheetData>")
        rows.forEachIndexed { r, row ->
            sb.append("<row r=\"${r + 1}\">")
            row.forEachIndexed { c, value ->
                val ref = columnName(c) + (r + 1)
                sb.append("<c r=\"$ref\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                sb.append(xmlEscape(value))
                sb.append("</t></is></c>")
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun columnName(index: Int): String {
        var i = index
        val sb = StringBuilder()
        while (i >= 0) {
            sb.insert(0, ('A' + (i % 26)))
            i = i / 26 - 1
        }
        return sb.toString()
    }

    private fun xmlEscape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    fun readCsv(input: InputStream): List<List<String>> {
        val bytes = input.readBytes()
        val text = decodeText(bytes).trimStart('\uFEFF')
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                quoted -> {
                    if (ch == '"') {
                        if (i + 1 < text.length && text[i + 1] == '"') {
                            cell.append('"'); i++
                        } else quoted = false
                    } else cell.append(ch)
                }
                ch == '"' -> quoted = true
                ch == ',' -> { row.add(cell.toString()); cell.clear() }
                ch == '\n' -> {
                    row.add(cell.toString().trimEnd('\r')); cell.clear()
                    if (row.any { it.isNotBlank() }) rows.add(row)
                    row = mutableListOf()
                }
                ch == '\r' -> Unit
                else -> cell.append(ch)
            }
            i++
        }
        if (cell.isNotEmpty() || row.isNotEmpty()) {
            row.add(cell.toString())
            if (row.any { it.isNotBlank() }) rows.add(row)
        }
        return rows
    }

    fun readXlsx(input: InputStream): List<List<String>> {
        val bytes = input.readBytes()
        val central = runCatching { readXlsxFromCentralDirectory(bytes) }.getOrNull()
        if (central != null && central.first.isNotEmpty()) {
            val shared = central.second?.let { parseSharedStrings(it) } ?: emptyList()
            val parsed = runCatching { parseSheet(central.first, shared) }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) return parsed
        }
        return readXlsxFromStream(bytes)
    }

    private fun readXlsxFromStream(bytes: ByteArray): List<List<String>> {
        // 多工作表时优先「明细 / 账单」页，其次取第一个，绝不盲目取最后一个（可能正好是汇总页）。
        var sheetXml: String? = null
        var preferredSheet: String? = null
        var sharedXml: String? = null
        ZipInputStream(java.io.ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                if (name.startsWith("xl/worksheets/") && name.endsWith(".xml")) {
                    val entryBytes = readZipEntrySafely(zip)
                    if (entryBytes.isNotEmpty()) {
                        val xml = entryBytes.toString(Charsets.UTF_8)
                        if (sheetXml == null) sheetXml = xml
                        if (preferredSheet == null && (xml.contains("明细") || xml.contains("账单"))) preferredSheet = xml
                    }
                } else if (name == "xl/sharedStrings.xml") {
                    val entryBytes = readZipEntrySafely(zip)
                    if (entryBytes.isNotEmpty()) sharedXml = entryBytes.toString(Charsets.UTF_8)
                }
                entry = runCatching { zip.nextEntry }.getOrNull()
            }
        }
        val sheet = preferredSheet ?: sheetXml ?: return emptyList()
        val shared = sharedXml?.let { parseSharedStrings(it) } ?: emptyList()
        return parseSheet(sheet, shared)
    }

    /**
     * 不依赖本地条目头里的 size，直接从 ZIP 中央目录取出工作表与共享字符串。
     * 可兼容把本地 size 写成 0、只有中央目录 size 正确的外部分账文件。
     */
    private fun readXlsxFromCentralDirectory(bytes: ByteArray): Pair<String, String?>? {
        val eocd = (bytes.size - 22 downTo maxOf(0, bytes.size - 22 - 0xFFFF))
            .firstOrNull { offset -> u32(bytes, offset) == 0x06054b50L } ?: return null
        val centralOffset = u32(bytes, eocd + 16).toInt()
        var pointer = centralOffset
        var sheetXml: String? = null
        var preferredSheet: String? = null
        var sharedXml: String? = null
        while (pointer + 46 <= bytes.size && u32(bytes, pointer) == 0x02014b50L) {
            val method = u16(bytes, pointer + 10)
            val compressedSize = u32(bytes, pointer + 20).toLong()
            val nameLength = u16(bytes, pointer + 28)
            val extraLength = u16(bytes, pointer + 30)
            val commentLength = u16(bytes, pointer + 32)
            val localOffset = u32(bytes, pointer + 42).toInt()
            val name = String(bytes, pointer + 46, nameLength, Charsets.UTF_8)
            val isSheet = name.startsWith("xl/worksheets/") && name.endsWith(".xml")
            val isShared = name == "xl/sharedStrings.xml"
            if ((isSheet || isShared) && compressedSize != 0xFFFFFFFFL) {
                val start = localOffset + 30 + u16(bytes, localOffset + 26) + u16(bytes, localOffset + 28)
                if (start >= 0 && start + compressedSize <= bytes.size) {
                    val raw = bytes.copyOfRange(start, (start + compressedSize).toInt())
                    val content = if (method == 0) raw else inflateRaw(raw) ?: ByteArray(0)
                    if (content.isNotEmpty()) {
                        if (isSheet) {
                            val xml = content.toString(Charsets.UTF_8)
                            if (sheetXml == null) sheetXml = xml
                            if (preferredSheet == null && (xml.contains("明细") || xml.contains("账单"))) preferredSheet = xml
                        } else sharedXml = content.toString(Charsets.UTF_8)
                    }
                }
            }
            pointer += 46 + nameLength + extraLength + commentLength
        }
        return (preferredSheet ?: sheetXml)?.let { it to sharedXml }
    }

    private fun inflateRaw(data: ByteArray): ByteArray? = runCatching {
        val inflater = java.util.zip.Inflater(true)
        try {
            inflater.setInput(data)
            val out = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (!inflater.finished()) {
                val count = inflater.inflate(buffer)
                if (count == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                } else out.write(buffer, 0, count)
            }
            out.toByteArray()
        } finally {
            inflater.end()
        }
    }.getOrNull()

    private fun u16(bytes: ByteArray, offset: Int): Int {
        if (offset + 2 > bytes.size) return 0
        return (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)
    }

    private fun u32(bytes: ByteArray, offset: Int): Long {
        if (offset + 4 > bytes.size) return 0
        return (bytes[offset].toLong() and 0xFF) or
            ((bytes[offset + 1].toLong() and 0xFF) shl 8) or
            ((bytes[offset + 2].toLong() and 0xFF) shl 16) or
            ((bytes[offset + 3].toLong() and 0xFF) shl 24)
    }

    private fun readZipEntrySafely(zip: ZipInputStream): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        try {
            while (true) {
                val read = zip.read(buffer)
                if (read < 0) break
                out.write(buffer, 0, read)
            }
        } catch (_: java.util.zip.ZipException) {
            // 有些文件把本地条目 size 写成 0，实际数据已完整解压，这里保留已读内容
        }
        return out.toByteArray()
    }

    private fun parseSharedStrings(xml: String): List<String> {
        val result = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(xml.reader())
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "si") {
                result.add(readText(parser, "si"))
            }
            event = parser.next()
        }
        return result
    }

    private fun parseSheet(xml: String, shared: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(xml.reader())
        var event = parser.eventType
        var cells: MutableMap<Int, String>? = null
        var type: String? = null
        var col = 0
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> cells = mutableMapOf()
                    "c" -> {
                        type = parser.getAttributeValue(null, "t")
                        col = columnIndex(parser.getAttributeValue(null, "r"))
                    }
                    "t" -> if (cells != null) cells!![col] = parser.nextText()
                    "v" -> if (cells != null) {
                        val raw = parser.nextText()
                        cells!![col] = if (type == "s") shared.getOrElse(raw.toIntOrNull() ?: -1) { raw } else raw
                    }
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    "row" -> {
                        cells?.let {
                            if (it.isNotEmpty()) {
                                val size = it.keys.max() + 1
                                rows.add((0 until size).map { index -> it[index] ?: "" })
                            }
                        }
                        cells = null
                    }
                    "c" -> type = null
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun columnIndex(ref: String?): Int {
        if (ref.isNullOrBlank()) return 0
        var value = 0
        for (ch in ref) {
            if (ch.isLetter()) value = value * 26 + (ch.uppercaseChar() - 'A' + 1)
            else break
        }
        return (value - 1).coerceAtLeast(0)
    }

    private fun readText(parser: XmlPullParser, outerTag: String): String {
        val sb = StringBuilder()
        var depth = 0
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> if (parser.name == "t") {
                    sb.append(parser.nextText())
                }
                XmlPullParser.END_TAG -> if (parser.name == outerTag) break
            }
            event = parser.next()
        }
        return sb.toString()
    }
}
