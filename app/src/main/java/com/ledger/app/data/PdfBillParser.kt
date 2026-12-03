package com.ledger.app.data

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.ByteArrayInputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * 银行 PDF 月结单/流水解析。
 *
 * PDF 里没有统一表格格式，不同银行列顺序也不同。这里以「日期 + 摘要 + 金额 + 余额」为主线：
 * 遇到期初/上期余额先记下，再用后一笔余额变化推断收入还是支出，兼容没有明确收/支列的账单。
 */
object PdfBillParser {

    private val header = listOf("日期", "类型", "分类", "标题", "金额", "币种", "折合人民币", "备注")
    private val moneyRegex = Regex("""(?<![\dA-Za-z])-?(?:\d{1,3}(?:,\d{3})*|\d+)\.\d{2}(?![\dA-Za-z])""")
    private val dateIsoRegex = Regex("""^(\d{4})-(\d{2})-(\d{2})\s+(.*)$""")
    private val dateDmyRegex = Regex("""^(\d{1,2})\s+(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)(?:\s+(\d{4}))?\s+(.*)$""", RegexOption.IGNORE_CASE)
    private val dateMdyRegex = Regex("""^(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)-(\d{1,2})-(\d{4})\s+(.*)$""", RegexOption.IGNORE_CASE)

    // 兼容 2026-11-23 / 2026/11/23 / 2026.11.23 / 2026年11月23日，日期可单独成行，时间可有可无
    private val timePart = """(?:\s*(\d{1,2}):(\d{2})(?::(\d{2}))?)"""
    private val dateYmdRegex = Regex("""^(\d{4})[-/.](\d{1,2})[-/.](\d{1,2})$timePart?(?:\s+(.*))?${'$'}""", RegexOption.IGNORE_CASE)
    private val dateCnRegex = Regex("""^(\d{4})\s*年\s*(\d{1,2})\s*月\s*(\d{1,2})\s*日$timePart?(?:\s+(.*))?${'$'}""")
    private val dateDmyNumRegex = Regex("""^(\d{1,2})[-/.](\d{1,2})[-/.](\d{4})$timePart?(?:\s+(.*))?${'$'}""")
    private val timeOnlyRegexEx = Regex("""^\d{1,2}:\d{2}(?::\d{2})?${'$'}""")
    private val leadingTimeRegex = Regex("""^\d{1,2}:\d{2}(?::\d{2})?""")
    private val timeOnlyRegex = Regex("""^\d{1,2}:\d{2}:\d{2}$""")
    private val monthMap = mapOf(
        "jan" to 0, "feb" to 1, "mar" to 2, "apr" to 3, "may" to 4, "jun" to 5,
        "jul" to 6, "aug" to 7, "sep" to 8, "oct" to 9, "nov" to 10, "dec" to 11
    )

    fun parse(bytes: ByteArray): List<List<String>> {
        val document = PDDocument.load(ByteArrayInputStream(bytes))
        try {
            // 部分银行 PDF 不允许复制文本，但账单本身是用户自己的文件，这里解除只读权限后提取文字
            document.setAllSecurityToBeRemoved(true)
            val text = PDFTextStripper().apply { sortByPosition = true }.getText(document)
            return parseText(text)
        } finally {
            document.close()
        }
    }

    fun parseText(text: String): List<List<String>> {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return emptyList()
        val rows = if (lines.any { it.contains("中国邮政储蓄银行") || it.contains("借记账户历史明细") }) {
            parsePostal(lines)
        } else {
            parseGeneric(lines, text)
        }
        if (rows.isEmpty()) return emptyList()
        return buildList {
            add(header)
            rows.sortedBy { it.millis }.forEach { (millis, type, title, amount, currency, note) ->
                val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(millis)
                add(listOf(date, type, "", title, String.format(Locale.US, "%.2f", amount), currency, "", note))
            }
        }
    }

    private data class ParsedRow(
        val millis: Long,
        val type: String,
        val title: String,
        val amount: Double,
        val currency: String,
        val note: String
    )

    private fun parsePostal(lines: List<String>): List<ParsedRow> {
        val out = ArrayList<ParsedRow>()
        var i = 0
        while (i < lines.size) {
            val m = dateIsoRegex.matchEntire(lines[i])
            if (m == null) { i++; continue }
            val date = m.groupValues[1] + "-" + m.groupValues[2] + "-" + m.groupValues[3]
            var time = ""
            if (i + 1 < lines.size && timeOnlyRegex.matches(lines[i + 1])) time = " " + lines[i + 1]
            val rest = m.groupValues[4]
            val nums = moneyRegex.findAll(rest).map { it.value.replace(",", "").toDouble() }.toList()
            if (nums.size >= 2) {
                val amount = nums[0]
                // 跳过 子账号/储种/币种/钞汇，只保留余额之后的对方户名、摘要等
                val balanceEnd = moneyRegex.find(rest)?.let { first ->
                    moneyRegex.find(rest, first.range.last + 1)?.range?.last
                } ?: rest.length
                val remainder = rest.substring((balanceEnd + 1).coerceAtMost(rest.length))
                    .trim().replace(Regex("""\s+"""), " ")
                val title = pickTitle(remainder).ifBlank { "邮储银行交易" }
                val millis = parseMillis(date + time)
                if (millis != null && amount != 0.0) {
                    out.add(
                        ParsedRow(
                            millis = millis,
                            type = if (amount < 0) "支出" else "收入",
                            title = title,
                            amount = kotlin.math.abs(amount),
                            currency = "CNY",
                            note = (remainder + if (time.isNotEmpty()) " · $time" else "").take(180)
                        )
                    )
                }
            }
            i++
        }
        return out
    }

    private data class BlockLine(val text: String, val money: List<Double>)

    private fun parseGeneric(lines: List<String>, wholeText: String): List<ParsedRow> {
        val fallbackYear = Regex("""(?:Statement Date|賬單日|结单日期)[^\d]*(?:\d{1,2}\s+\w+\s+)?(20\d{2})""", RegexOption.IGNORE_CASE)
            .find(wholeText)?.groupValues?.get(1)?.toIntOrNull()
            ?: Regex("""(20\d{2})""").find(wholeText)?.groupValues?.get(1)?.toIntOrNull()
            ?: Calendar.getInstance().get(Calendar.YEAR)

        val out = ArrayList<ParsedRow>()
        var currentCurrency = if (wholeText.contains("HKD") || wholeText.contains("港元")) "HKD" else "CNY"
        var previousBalance: Double? = null
        var blockDate: Long? = null
        var blockDateText = ""
        var blockLines = ArrayList<BlockLine>()
        var descBuffer = StringBuilder()

        fun currencyFromLine(line: String) {
            when {
                line.contains("HKD Savings") || line.contains("HKD-") || line.contains("港元活期") || line.contains("港元钱罐") -> currentCurrency = "HKD"
                line.contains("CNY 人民币") || line.contains("CNY Savings") -> currentCurrency = "CNY"
                line.contains("USD 美元") || line.contains("USD Savings") -> currentCurrency = "USD"
                line.contains("Foreign Currency Savings") -> Unit
            }
        }

        fun finishBlock() {
            val date = blockDate ?: return
            val note = blockLines.joinToString(" ") { it.text }.take(220)
            val groups = blockLines.filter { it.money.isNotEmpty() }
            if (groups.isEmpty()) {
                blockDate = null; blockLines = ArrayList(); descBuffer = StringBuilder(); return
            }
            var running = previousBalance
            for ((index, group) in groups.withIndex()) {
                val explicitBalance = if (group.money.size >= 2) group.money.last() else null
                val amount = if (group.money.size >= 2) group.money.first() else group.money.first()
                if (amount <= 0.0) continue
                val isCreditWord = group.text.contains("CREDIT", true) || group.text.contains("REBATE", true) ||
                    group.text.contains("存入") || group.text.contains("退款") || group.text.contains("退货") ||
                    group.text.contains("Deposit", true)
                val type = when {
                    explicitBalance != null && running != null -> if (explicitBalance > running!! + 0.0001) "收入" else "支出"
                    isCreditWord -> "收入"
                    else -> "支出"
                }
                val title = cleanDescription(blockLines.firstOrNull { it.text.isNotBlank() }?.text ?: group.text)
                    .take(60)
                    .ifBlank { if (type == "收入") "银行入账" else "银行支出" }
                out.add(
                    ParsedRow(
                        millis = date,
                        type = type,
                        title = title,
                        amount = kotlin.math.abs(amount),
                        currency = currentCurrency,
                        note = note
                    )
                )
                running = explicitBalance ?: (if (type == "收入") (running ?: 0.0) + amount else (running ?: 0.0) - amount)
                if (explicitBalance != null) previousBalance = explicitBalance
            }
            blockDate = null
            blockLines = ArrayList()
            descBuffer = StringBuilder()
        }

        for (line in lines) {
            val opening = line.contains("Opening balance", true) || line.contains("B/F BALANCE", true) || line.contains("C/F BALANCE", true) ||
                line.contains("Account Balance as of", true) || line.contains("上期结余") || line.contains("期初余额")
            val stop = line.startsWith("Important Notice") || line.contains("ZA Bank Limited") ||
                line.contains("月結單重要資料") || line.contains("www.elebank.com") ||
                line.startsWith("Page ") || line.matches(Regex("""第\s*\d+\s*页\s*/.*""")) ||
                line.startsWith("Transaction Summary") || line.contains("C/F BALANCE", true) ||
                line.startsWith("CONSOLIDATED MONTHLY STATEMENT")

            currencyFromLine(line)

            if (opening) {
                finishBlock()
                previousBalance = moneyRegex.findAll(line).lastOrNull()?.value?.replace(",", "")?.toDoubleOrNull()
                continue
            }

            if (stop) {
                finishBlock()
                continue
            }

            val date = parseDatePrefix(line, fallbackYear)
            if (date != null) {
                val rest = date.third
                // 账单周期「01 Oct 2026 - 31 Oct 2026」不是交易
                if (rest.startsWith("-") && rest.contains(Regex("""\d{1,2}\s+\w+\s+\d{4}"""))) continue
                finishBlock()
                blockDate = date.first
                blockDateText = date.second
                blockLines = ArrayList()
                descBuffer = StringBuilder()
                val money = moneyRegex.findAll(rest).map { it.value.replace(",", "").toDouble() }.toList()
                blockLines.add(BlockLine(rest, money))
                descBuffer.append(cleanDescription(rest)).append(' ')
                continue
            }

            if (blockDate != null) {
                // 有些账单把交易时间单独放一行（如 11:13:02），补到当前这笔的日期上
                if (timeOnlyRegexEx.matches(line)) {
                    blockDate = withTimeOfDay(blockDate!!, line)
                    descBuffer.append(line).append(' ')
                    continue
                }
                // 行首带时间（如「22:05:41 MEITUAN 30.00」）时同样补上，避免时间一直是 0 点
                if (!hasTimeOfDayIn(blockDate!!)) {
                    leadingTimeRegex.find(line)?.value?.let { blockDate = withTimeOfDay(blockDate!!, it) }
                }
                val money = moneyRegex.findAll(line).map { it.value.replace(",", "").toDouble() }.toList()
                val isCurrencyOnly = line.matches(Regex("""(?:CNY|HKD|USD)\s+\d+(?:\.\d{2})?""", RegexOption.IGNORE_CASE))
                if (money.isNotEmpty() && !isCurrencyOnly && !line.contains("CNY 1.00=", true) && !line.contains("Exchange Rate", true)) {
                    blockLines.add(BlockLine(line, money))
                } else {
                    descBuffer.append(cleanDescription(line)).append(' ')
                }
            }
        }
        finishBlock()
        return out
    }

    /** 返回 (时间戳, 日期原文, 去掉日期后的剩余文本) */
    private fun parseDatePrefix(line: String, fallbackYear: Int): Triple<Long, String, String>? {
        // 年-月-日（- / . 分隔，日期后可跟时间，也可整行只有日期）
        dateYmdRegex.matchEntire(line)?.let { m ->
            val millis = buildMillis(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt(),
                m.groupValues[4], m.groupValues[5], m.groupValues[6]) ?: return@let
            return Triple(millis, "${m.groupValues[1]}-${m.groupValues[2]}-${m.groupValues[3]}", m.groupValues[7])
        }
        // 2026年11月23日
        dateCnRegex.matchEntire(line)?.let { m ->
            val millis = buildMillis(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt(),
                m.groupValues[4], m.groupValues[5], m.groupValues[6]) ?: return@let
            return Triple(millis, "${m.groupValues[1]}年${m.groupValues[2]}月${m.groupValues[3]}日", m.groupValues[7])
        }
        // 日/月/年（欧洲常见写法）
        dateDmyNumRegex.matchEntire(line)?.let { m ->
            val day = m.groupValues[1].toInt()
            val month = m.groupValues[2].toInt()
            if (month !in 1..12 || day !in 1..31) return@let
            val millis = buildMillis(m.groupValues[3].toInt(), month, day,
                m.groupValues[4], m.groupValues[5], m.groupValues[6]) ?: return@let
            return Triple(millis, "${m.groupValues[3]}-$month-$day", m.groupValues[7])
        }
        dateIsoRegex.matchEntire(line)?.let { m ->
            val millis = parseMillis("${m.groupValues[1]}-${m.groupValues[2]}-${m.groupValues[3]}")
            if (millis != null) return Triple(millis, m.groupValues[1], m.groupValues[4])
        }
        dateDmyRegex.matchEntire(line)?.let { m ->
            val day = m.groupValues[1].toInt()
            val month = monthMap[m.groupValues[2].lowercase()] ?: return@let
            val year = m.groupValues[3].toIntOrNull() ?: fallbackYear
            val millis = calendarMillis(year, month, day, timeFromText(m.groupValues[4])) ?: return@let
            return Triple(millis, "${m.groupValues[2]} $day", m.groupValues[4])
        }
        dateMdyRegex.matchEntire(line)?.let { m ->
            val month = monthMap[m.groupValues[1].lowercase()] ?: return@let
            val day = m.groupValues[2].toIntOrNull() ?: return@let
            val year = m.groupValues[3].toIntOrNull() ?: fallbackYear
            val millis = calendarMillis(year, month, day, timeFromText(m.groupValues[4])) ?: return@let
            return Triple(millis, "${m.groupValues[1]}-$day", m.groupValues[4])
        }
        return null
    }

    private fun parseMillis(text: String): Long? {
        val patterns = listOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd")
        for (p in patterns) {
            runCatching {
                val fmt = SimpleDateFormat(p, Locale.CHINA).apply { isLenient = false }
                return fmt.parse(text)?.time
            }
        }
        return null
    }

    private fun calendarMillis(year: Int, month: Int, day: Int, hms: IntArray? = null): Long? {
        if (year !in 1980..2100 || month !in 0..11 || day !in 1..31) return null
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year); set(Calendar.MONTH, month); set(Calendar.DAY_OF_MONTH, day)
            if (hms != null) {
                set(Calendar.HOUR_OF_DAY, hms[0]); set(Calendar.MINUTE, hms[1]); set(Calendar.SECOND, hms[2])
            }
        }
        // Calendar 会把 2 月 30 日这类非法日期顺延，这里校验回填后是否仍是同一天
        if (cal.get(Calendar.YEAR) != year || cal.get(Calendar.MONTH) != month || cal.get(Calendar.DAY_OF_MONTH) != day) return null
        return cal.timeInMillis
    }

    /** 从「日期后面的剩余文本」里取时间，例如「2026-11-23 11:13:02 摘要…」 */
    private fun timeFromText(text: String): IntArray? {
        val m = Regex("""^\s*(\d{1,2}):(\d{2})(?::(\d{2}))?${'$'}""").find(text.trim().substringBefore(' ')) ?: return null
        val h = m.groupValues[1].toIntOrNull() ?: return null
        val mi = m.groupValues[2].toIntOrNull() ?: return null
        val se = m.groupValues[3].toIntOrNull() ?: 0
        if (h !in 0..23 || mi !in 0..59 || se !in 0..59) return null
        return intArrayOf(h, mi, se)
    }

    private fun hasTimeOfDayIn(millis: Long): Boolean {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        return c.get(Calendar.HOUR_OF_DAY) != 0 || c.get(Calendar.MINUTE) != 0 || c.get(Calendar.SECOND) != 0
    }

    /** 把「时:分[:秒]」补到已有日期上，用于时间单独成行的账单 */
    private fun withTimeOfDay(millis: Long, text: String): Long {
        val parts = text.trim().split(':')
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return millis
        val mi = parts.getOrNull(1)?.toIntOrNull() ?: return millis
        val se = parts.getOrNull(2)?.toIntOrNull() ?: return millis
        if (h !in 0..23 || mi !in 0..59 || se !in 0..59) return millis
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, mi); set(Calendar.SECOND, se); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun buildMillis(year: Int, month: Int, day: Int, hStr: String, mStr: String, sStr: String): Long? {
        val h = hStr.toIntOrNull() ?: 0
        val mi = mStr.toIntOrNull() ?: 0
        val se = sStr.toIntOrNull() ?: 0
        if (h !in 0..23 || mi !in 0..59 || se !in 0..59) return null
        return calendarMillis(year, month - 1, day, intArrayOf(h, mi, se))
    }

    private fun cleanDescription(text: String): String =
        text.replace(moneyRegex, " ")
            .replace(Regex("""(?:CNY|HKD|USD)\s*\d+(?:\.\d+)?""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""\d+(?:\.\d+)?\s*RT""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

    private fun pickTitle(text: String): String {
        val generic = setOf("快捷支付", "系统自动", "银联前置", "银联快捷", "退货", "消费", "转账", "收入", "支出")
        val tokens = text.split(' ').filter { it.isNotBlank() }
        val meaningful = tokens.firstOrNull { token ->
            token.length >= 2 && token.any { it.code in 0x4E00..0x9FFF } && token !in generic && !token.matches(Regex("""\d+"""))
        }
        return (meaningful ?: tokens.firstOrNull { token -> token.any { it.isLetter() } } ?: "").take(50)
    }
}
