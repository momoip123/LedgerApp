package com.ledger.app.ui.screens.stats

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Surface
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import com.ledger.app.ui.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ledger.app.data.local.TransactionEntity
import com.ledger.app.data.model.TransactionType
import com.ledger.app.data.model.categoryOf
import com.ledger.app.ui.LedgerState
import com.ledger.app.ui.theme.Navy
import com.ledger.app.ui.theme.Slate
import com.ledger.app.ui.theme.glassPanel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.absoluteValue
import kotlin.math.max
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import com.ledger.app.ui.glass.hazeTopBar
import com.ledger.app.ui.glass.hazeBottomBar
import com.ledger.app.ui.glass.GlassPerformance

private val PrimaryBlue = Color(0xFF2E6BE6)
private val OptionBlue = Color(0xFF00A8FF)
private val OptionTrack = Color(0xFFE8F3FC)
private val CardWhite = Color(0xFFFFFFFF)
private val HintGray = Color(0xFF999999)
private val IncomeGreen = Color(0xFF14A06A)

private enum class ReportPeriod(val label: String) { WEEK("周报"), MONTH("月报"), YEAR("年报"), CUSTOM("自定义") }

private data class ReportSummary(
    val totalCents: Long,
    val avgCents: Long,
    val momDiffCents: Long,
    val balanceCents: Long,
    val titlePrefix: String
)

private data class TrendPoint(
    val label: String,
    val amountCents: Long,
    val count: Int = 0,
    val startMillis: Long = 0L,
    val endMillis: Long = 0L
)

private data class CategoryStat(
    val name: String,
    val count: Int,
    val amountCents: Long,
    val ratio: Float,
    val color: Color
)

private data class TransactionItem(
    val id: Long,
    val category: String,
    val source: String,
    val timeText: String,
    val merchant: String,
    val amountCents: Long,
    val color: Color,
    val income: Boolean
)

private data class MonthBarStat(
    val label: String,
    val amountCents: Long,
    val isCurrent: Boolean,
    val startMillis: Long,
    val endMillis: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    state: LedgerState,
    onScrolledChange: (Boolean) -> Unit = {},
    onBack: () -> Unit = {}
) {
    val calendar = remember { Calendar.getInstance() }
    val latestRecordCal = remember(state.transactions) {
        state.transactions.maxOfOrNull { it.occurredAt }?.let {
            Calendar.getInstance().apply { timeInMillis = it }
        }
    }
    var period by remember { mutableStateOf(ReportPeriod.MONTH) }
    var mode by remember { mutableStateOf(TransactionType.EXPENSE) }
    var year by remember(latestRecordCal) {
        mutableIntStateOf(latestRecordCal?.get(Calendar.YEAR) ?: calendar.get(Calendar.YEAR))
    }
    var month by remember(latestRecordCal) {
        mutableIntStateOf(latestRecordCal?.get(Calendar.MONTH) ?: calendar.get(Calendar.MONTH))
    }
    val availableMonths = remember(state.transactions) {
        state.transactions.map {
            val c = Calendar.getInstance().apply { timeInMillis = it.occurredAt }
            c.get(Calendar.YEAR) * 12 + c.get(Calendar.MONTH)
        }.toSet()
    }
    val availableYears = remember(state.transactions) {
        state.transactions.map {
            Calendar.getInstance().apply { timeInMillis = it.occurredAt }.get(Calendar.YEAR)
        }.toSet()
    }
    var customStart by remember { mutableLongStateOf(0L) }
    var customEnd by remember { mutableLongStateOf(0L) }
    var showRangePicker by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var detailTitle by remember { mutableStateOf<String?>(null) }
    var detailItems by remember { mutableStateOf<List<TransactionEntity>>(emptyList()) }

    val modeText = com.ledger.app.ui.i18n.I18n.tr(mode.label)
    val periodText = when (period) {
        ReportPeriod.WEEK -> com.ledger.app.ui.i18n.I18n.tr("近7天")
        ReportPeriod.YEAR -> year.toString()
        ReportPeriod.MONTH -> com.ledger.app.ui.i18n.I18n.tr("${month + 1}月")
        ReportPeriod.CUSTOM -> com.ledger.app.ui.i18n.I18n.tr("本期")
    }

    LaunchedEffect(period, mode, year, month) { onScrolledChange(false) }

    val anchorCal = remember(year, month) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
    }

    val range: Pair<Long, Long> = remember(period, year, month, customStart, customEnd) {
        when (period) {
            ReportPeriod.WEEK -> {
                val end = (latestRecordCal?.clone() as? Calendar ?: Calendar.getInstance()).apply {
                    set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
                }
                val start = (end.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, -6)
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                start.timeInMillis to end.timeInMillis
            }
            ReportPeriod.MONTH -> {
                val start = anchorCal.timeInMillis
                val now = Calendar.getInstance()
                val end = if (now.get(Calendar.YEAR) == year && now.get(Calendar.MONTH) == month) {
                    (now.clone() as Calendar).apply {
                        set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
                    }
                } else {
                    (anchorCal.clone() as Calendar).apply { add(Calendar.MONTH, 1); add(Calendar.MILLISECOND, -1) }
                }
                start to end.timeInMillis
            }
            ReportPeriod.YEAR -> {
                val start = (anchorCal.clone() as Calendar).apply { set(Calendar.MONTH, Calendar.JANUARY); set(Calendar.DAY_OF_MONTH, 1) }
                val end = (start.clone() as Calendar).apply { add(Calendar.YEAR, 1); add(Calendar.MILLISECOND, -1) }
                start.timeInMillis to end.timeInMillis
            }
            ReportPeriod.CUSTOM -> if (customStart > 0 && customEnd > customStart) customStart to customEnd else {
                val start = anchorCal.timeInMillis
                val end = (anchorCal.clone() as Calendar).apply { add(Calendar.MONTH, 1); add(Calendar.MILLISECOND, -1) }
                start to end.timeInMillis
            }
        }
    }

    val periodLabel = com.ledger.app.ui.i18n.I18n.tr(when (period) {
        ReportPeriod.WEEK -> {
            val fmt = SimpleDateFormat("M/d", Locale.CHINA)
            "${fmt.format(Date(range.first))} - ${fmt.format(Date(range.second))}"
        }
        ReportPeriod.YEAR -> "${year}年"
        ReportPeriod.MONTH -> "${year}年${month + 1}月"
        ReportPeriod.CUSTOM -> if (customStart > 0 && customEnd > 0) {
            val fmt = SimpleDateFormat("M/d", Locale.CHINA)
            "${fmt.format(Date(customStart))} - ${fmt.format(Date(customEnd))}"
        } else "选择日期范围"
    })

    val trendTitle = "$periodText $modeText ${com.ledger.app.ui.i18n.I18n.tr("趋势")}"

    val inRange = remember(state.transactions, range, mode) {
        state.transactions.filter { it.occurredAt in range.first..range.second }
    }
    val filtered = remember(inRange, mode) { inRange.filter { it.type == mode.name } }

    // 上一周期，用于环比
    val prevRange: Pair<Long, Long> = remember(period, range, year, month) {
        val start = Calendar.getInstance().apply { timeInMillis = range.first }
        val end = Calendar.getInstance().apply { timeInMillis = range.second }
        when (period) {
            ReportPeriod.WEEK -> {
                start.add(Calendar.DAY_OF_YEAR, -7); end.add(Calendar.DAY_OF_YEAR, -7)
            }
            ReportPeriod.YEAR -> {
                start.add(Calendar.YEAR, -1); end.add(Calendar.YEAR, -1)
            }
            else -> {
                start.add(Calendar.MONTH, -1); end.add(Calendar.MONTH, -1)
            }
        }
        start.timeInMillis to end.timeInMillis
    }
    val prevTotal = remember(state.transactions, prevRange, mode) {
        state.transactions.filter {
            it.type == mode.name && it.occurredAt in prevRange.first..prevRange.second
        }.sumOf { it.cnyCents }
    }

    val totalCents = remember(filtered) { filtered.sumOf { it.cnyCents } }
    val balanceCents = remember(inRange) {
        inRange.filter { it.type == TransactionType.INCOME.name }.sumOf { it.cnyCents } -
            inRange.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.cnyCents }
    }
    val dayCount = remember(period, range) {
        val days = ((range.second - range.first) / 86_400_000L).toInt() + 1
        if (period == ReportPeriod.MONTH) {
            val now = Calendar.getInstance()
            if (now.get(Calendar.YEAR) == year && now.get(Calendar.MONTH) == month) max(1, now.get(Calendar.DAY_OF_MONTH)) else max(1, days)
        } else max(1, days)
    }
    val summary = ReportSummary(
        totalCents = totalCents,
        avgCents = totalCents / dayCount,
        momDiffCents = totalCents - prevTotal,
        balanceCents = balanceCents,
        titlePrefix = when (period) {
            ReportPeriod.MONTH -> "${month + 1}月"
            ReportPeriod.YEAR -> "${year}年"
            ReportPeriod.WEEK -> "近7天"
            ReportPeriod.CUSTOM -> "本期"
        }
    )

    val trend = remember(filtered, range, period) { buildTrend(filtered, range, period) }
    val categoryStats = remember(filtered, totalCents) { buildCategoryStats(filtered, totalCents, false) }
    val monthBars = remember(state.transactions, mode, year, month) { buildMonthBars(state.transactions, mode, year, month) }
    val ranking = remember(filtered) {
        filtered.sortedByDescending { it.cnyCents }.map { transactionItem(it, mode) }
    }

    val screenHaze = androidx.compose.runtime.remember { HazeState() }
    Column(modifier = Modifier.fillMaxSize()) {
        ReportTopBar(onBack = onBack)
        PeriodTabs(selected = period, onSelect = { p ->
            period = p
            if (p == ReportPeriod.CUSTOM) {
                if (customStart <= 0L) {
                    val end = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
                    }
                    val start = (end.clone() as Calendar).apply {
                        add(Calendar.DAY_OF_YEAR, -14); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    }
                    customStart = start.timeInMillis
                    customEnd = end.timeInMillis
                }
                showRangePicker = true
            }
        })
        FilterBar(
            label = periodLabel,
            mode = mode,
            onMode = { mode = it },
            onPrev = {
                if (period == ReportPeriod.MONTH) {
                    val current = year * 12 + month
                    val target = availableMonths.filter { it < current }.maxOrNull()
                    if (target != null && target < current) {
                        year = target / 12
                        month = target % 12
                    }
                } else if (period == ReportPeriod.YEAR) {
                    val target = availableYears.filter { it < year }.maxOrNull()
                    if (target != null) year = target
                }
            },
            onNext = {
                if (period == ReportPeriod.MONTH) {
                    val current = year * 12 + month
                    val target = availableMonths.filter { it > current }.minOrNull()
                    if (target != null && target > current) {
                        year = target / 12
                        month = target % 12
                    }
                } else if (period == ReportPeriod.YEAR) {
                    val target = availableYears.filter { it > year }.minOrNull()
                    if (target != null) year = target
                }
            },
            showArrows = period != ReportPeriod.CUSTOM
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().hazeSource(screenHaze),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OverviewCard(
                    summary = summary,
                    mode = mode,
                    periodText = periodText,
                    count = filtered.size,
                    onOpenDetail = {
                        detailTitle = "$periodText $modeText ${com.ledger.app.ui.i18n.I18n.tr("全部明细")}"
                        detailItems = filtered.sortedByDescending { it.occurredAt }
                    }
                )
            }
            item {
                CategoryCard(
                    title = "$periodText $modeText ${com.ledger.app.ui.i18n.I18n.tr("分类构成")}",
                    stats = categoryStats,
                    totalCents = totalCents,
                    expanded = categoryExpanded,
                    onToggleExpand = { categoryExpanded = !categoryExpanded },
                    income = mode == TransactionType.INCOME,
                    transactions = filtered,
                    onOpenDetail = { name, list ->
                        detailTitle = "$name $modeText ${com.ledger.app.ui.i18n.I18n.tr("明细")}"
                        detailItems = list
                    }
                )
            }
            item {
                MonthCompareCard(
                    bars = monthBars,
                    mode = mode,
                    transactions = state.transactions,
                    onOpenDetail = { bar, list ->
                        detailTitle = "${com.ledger.app.ui.i18n.I18n.tr(bar.label)} $modeText ${com.ledger.app.ui.i18n.I18n.tr("明细")}"
                        detailItems = list
                    }
                )
            }
            item {
                RankingCard(
                    title = "$periodText $modeText ${com.ledger.app.ui.i18n.I18n.tr("排行")}",
                    items = ranking,
                    income = mode == TransactionType.INCOME,
                    transactions = filtered,
                    onOpenDetail = { name, list ->
                        detailTitle = name
                        detailItems = list
                    }
                )
            }
        }
        if (GlassPerformance.blurEnabled) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(32.dp)
                    .hazeTopBar(screenHaze)
            )
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(120.dp)
                    .hazeBottomBar(screenHaze)
            )
        }
        }
    }

    detailTitle?.let { title ->
        TransactionListDialog(
            title = title,
            items = detailItems,
            income = mode == TransactionType.INCOME,
            onDismiss = { detailTitle = null }
        )
    }

    if (showRangePicker) {
        val todayStart = remember { startOfDay(System.currentTimeMillis()) }
        val defaultStart = remember { addDays(todayStart, -14) }
        var selStart by remember {
            mutableLongStateOf(if (customStart > 0) startOfDay(customStart) else defaultStart)
        }
        var selEnd by remember {
            mutableLongStateOf(if (customEnd > 0) startOfDay(customEnd) else todayStart)
        }
        var shownMonth by remember { mutableLongStateOf(monthStartOf(selStart)) }

        val quickRanges = remember(todayStart) { buildQuickRanges(todayStart) }

        fun selectDay(day: Long) {
            if (selStart == selEnd) {
                if (day != selStart) {
                    val anchor = selStart
                    selStart = minOf(anchor, day)
                    selEnd = maxOf(anchor, day)
                }
            } else {
                selStart = day
                selEnd = day
            }
        }

        Dialog(
            onDismissRequest = { showRangePicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(26.dp),
                color = Color.White,
                tonalElevation = 1.dp,
                shadowElevation = 10.dp
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("选择日期范围", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111111))
                            Spacer(Modifier.height(2.dp))
                            Text("自定义报表统计区间", fontSize = 11.sp, color = HintGray)
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF6F7F9))
                                .clickable { showRangePicker = false },
                            contentAlignment = Alignment.Center
                        ) { Text("×", fontSize = 17.sp, color = Color(0xFF777777)) }
                    }

                    Spacer(Modifier.height(14.dp))

                    // 月份切换
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${yearOf(shownMonth)}年${monthOf(shownMonth) + 1}月",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF111111)
                        )
                        Spacer(Modifier.weight(1f))
                        MonthArrow(Icons.Filled.KeyboardArrowLeft) { shownMonth = addMonths(shownMonth, -1) }
                        Spacer(Modifier.width(8.dp))
                        MonthArrow(Icons.Filled.KeyboardArrowRight) { shownMonth = addMonths(shownMonth, 1) }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth()) {
                        listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                            Text(
                                label,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                fontSize = 11.sp,
                                color = Color(0xFFA3A3A3)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))

                    val daysInMonth = daysInMonthOf(shownMonth)
                    val firstOffset = mondayFirstOffset(shownMonth)
                    repeat(6) { week ->
                        Row(Modifier.fillMaxWidth()) {
                            repeat(7) { col ->
                                val dayNumber = week * 7 + col - firstOffset + 1
                                if (dayNumber in 1..daysInMonth) {
                                    val dayTime = dayMillis(shownMonth, dayNumber)
                                    val isStart = dayTime == selStart
                                    val isEnd = dayTime == selEnd
                                    val isEndpoint = isStart || isEnd
                                    val inRange = dayTime in selStart..selEnd
                                    val colInWeek = (mondayFirstOffset(dayTime))
                                    val leftRound = isStart || colInWeek == 0 || dayNumber == 1
                                    val rightRound = isEnd || colInWeek == 6 || dayNumber == daysInMonth
                                    val rangeShape = RoundedCornerShape(
                                        topStart = if (leftRound) 12.dp else 0.dp,
                                        bottomStart = if (leftRound) 12.dp else 0.dp,
                                        topEnd = if (rightRound) 12.dp else 0.dp,
                                        bottomEnd = if (rightRound) 12.dp else 0.dp
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clickable { selectDay(dayTime) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (inRange && selStart != selEnd) {
                                            Box(Modifier.fillMaxSize().clip(rangeShape).background(Color(0xFFE6EDF6)))
                                        }
                                        if (isEndpoint && selStart == selEnd) {
                                            Box(Modifier.size(34.dp).clip(CircleShape).background(PrimaryBlue))
                                        } else if (isEndpoint) {
                                            Box(Modifier.size(34.dp).clip(CircleShape).background(PrimaryBlue))
                                        } else if (dayTime == todayStart) {
                                            Box(
                                                Modifier.size(34.dp).clip(CircleShape)
                                                    .border(1.dp, PrimaryBlue.copy(alpha = 0.55f), CircleShape)
                                            )
                                        }
                                        Text(
                                            "$dayNumber",
                                            fontSize = 13.sp,
                                            fontWeight = if (isEndpoint) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isEndpoint) Color.White else Color(0xFF333333)
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.weight(1f).height(42.dp))
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // 快捷区间：今天 / 明天 / 本周 / 下周 / 本月
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        quickRanges.forEach { quick ->
                            val active = selStart == quick.start && selEnd == quick.end
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (active) Color(0xFFE6EDF6) else Color(0xFFF6F7F9))
                                    .clickable {
                                        selStart = quick.start
                                        selEnd = quick.end
                                        shownMonth = monthStartOf(quick.start)
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    quick.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) PrimaryBlue else Color(0xFF777777)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // 已选择区间
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("已选择", fontSize = 11.sp, color = HintGray)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (selStart == selEnd) formatDay(selStart)
                            else "${formatDay(selStart)} — ${formatDay(selEnd)}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF111111),
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFF0F4F8))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(com.ledger.app.ui.i18n.I18n.countUnit(daysBetween(selStart, selEnd) + 1, "天"), fontSize = 10.sp, color = Color(0xFF5F6B7A))
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { showRangePicker = false }) {
                            Text("取消", color = HintGray, fontSize = 13.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(PrimaryBlue)
                                .clickable {
                                    customStart = selStart
                                    customEnd = endOfDay(selEnd)
                                    period = ReportPeriod.CUSTOM
                                    showRangePicker = false
                                }
                                .padding(horizontal = 30.dp, vertical = 10.dp)
                        ) {
                            Text("确定", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniTransactionRow(tx: TransactionEntity, income: Boolean) {
    val cat = categoryOf(tx.category.substringBefore(" · "))
    val time = SimpleDateFormat("M/d HH:mm", Locale.CHINA).format(Date(tx.occurredAt))
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(26.dp).clip(CircleShape).background(cat.tint.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(cat.icon, null, tint = cat.tint, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            if (tx.title.isBlank()) {
                Text(cat.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF222222), maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                com.ledger.app.ui.i18n.RawText(tx.title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF222222), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                listOf(time, tx.category).joinToString(" · "),
                fontSize = 8.sp,
                color = HintGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (tx.note.isBlank()) {
                Text(com.ledger.app.ui.i18n.I18n.tr("无备注"), fontSize = 8.sp, color = HintGray, maxLines = 1)
            } else {
                com.ledger.app.ui.i18n.RawText(tx.note, fontSize = 8.sp, color = HintGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            (if (income) "+" else "-") + money(tx.cnyCents),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (income) IncomeGreen else Color(0xFF111111)
        )
    }
}

@Composable
private fun TransactionListDialog(
    title: String,
    items: List<TransactionEntity>,
    income: Boolean,
    onDismiss: () -> Unit
) {
    val total = items.sumOf { it.cnyCents }
    val fmt = remember { SimpleDateFormat("M月d日 HH:mm", Locale.CHINA) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            tonalElevation = 1.dp,
            shadowElevation = 10.dp
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111111), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "${com.ledger.app.ui.i18n.I18n.countUnit(items.size, "笔")} · ${com.ledger.app.ui.i18n.I18n.tr("合计")} ${money(total)} CNY",
                            fontSize = 10.sp,
                            color = HintGray
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF6F7F9))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) { Text("×", fontSize = 17.sp, color = Color(0xFF777777)) }
                }
                Spacer(Modifier.height(10.dp))
                if (items.isEmpty()) {
                    Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                        Text("暂无明细", fontSize = 12.sp, color = HintGray)
                    }
                } else {
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 440.dp)) {
                        items(items, key = { it.id }) { tx ->
                            val cat = categoryOf(tx.category.substringBefore(" · "))
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier.size(34.dp).clip(CircleShape).background(cat.tint.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) { Icon(cat.icon, null, tint = cat.tint, modifier = Modifier.size(17.dp)) }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    if (tx.title.isBlank()) {
                                        Text(cat.label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF222222), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    } else {
                                        com.ledger.app.ui.i18n.RawText(tx.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF222222), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        "${fmt.format(Date(tx.occurredAt))} · ${tx.category}",
                                        fontSize = 9.sp,
                                        color = HintGray
                                    )
                                    if (tx.note.isNotBlank()) {
                                        Spacer(Modifier.height(3.dp))
                                        com.ledger.app.ui.i18n.RawText(
                                            tx.note,
                                            fontSize = 9.sp,
                                            color = Slate,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    (if (income) "+" else "-") + money(tx.cnyCents),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (income) IncomeGreen else Color(0xFF111111)
                                )
                            }
                            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF2F4F7)))
                        }
                    }
                }
            }
        }
    }
}

private data class QuickRange(val label: String, val start: Long, val end: Long)

@Composable
private fun MonthArrow(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(Color(0xFFF6F7F9))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFF555555), modifier = Modifier.size(18.dp))
    }
}

private fun calOf(millis: Long): Calendar = Calendar.getInstance().apply { timeInMillis = millis }

private fun startOfDay(millis: Long): Long = (calOf(millis)).apply {
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun endOfDay(millis: Long): Long = (calOf(millis)).apply {
    set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
}.timeInMillis

private fun addDays(millis: Long, days: Int): Long = (calOf(millis)).apply {
    add(Calendar.DAY_OF_YEAR, days)
}.timeInMillis

private fun monthStartOf(millis: Long): Long = (calOf(millis)).apply {
    set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun addMonths(millis: Long, months: Int): Long = (calOf(millis)).apply {
    set(Calendar.DAY_OF_MONTH, 1)
    add(Calendar.MONTH, months)
}.timeInMillis

private fun yearOf(millis: Long): Int = calOf(millis).get(Calendar.YEAR)

private fun monthOf(millis: Long): Int = calOf(millis).get(Calendar.MONTH)

private fun daysInMonthOf(monthMillis: Long): Int = calOf(monthMillis).getActualMaximum(Calendar.DAY_OF_MONTH)

private fun dayMillis(monthMillis: Long, day: Int): Long = (calOf(monthMillis)).apply {
    set(Calendar.DAY_OF_MONTH, day); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun mondayFirstOffset(millis: Long): Int = (calOf(millis).get(Calendar.DAY_OF_WEEK) + 5) % 7

private fun daysBetween(start: Long, end: Long): Int =
    ((startOfDay(end) - startOfDay(start)) / 86_400_000L).toInt().coerceAtLeast(0)

private fun formatDay(millis: Long): String =
    SimpleDateFormat("yyyy/MM/dd", Locale.CHINA).format(Date(millis))

private fun buildQuickRanges(today: Long): List<QuickRange> {
    val weekStart = (calOf(today)).apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, -((get(Calendar.DAY_OF_WEEK) + 5) % 7))
    }.timeInMillis
    val nextWeekStart = addDays(weekStart, 7)
    val monthFirst = monthStartOf(today)
    val monthLast = dayMillis(monthFirst, daysInMonthOf(monthFirst))
    return listOf(
        QuickRange("今天", today, today),
        QuickRange("明天", addDays(today, 1), addDays(today, 1)),
        QuickRange("本周", weekStart, addDays(weekStart, 6)),
        QuickRange("下周", nextWeekStart, addDays(nextWeekStart, 6)),
        QuickRange("本月", monthFirst, monthLast)
    )
}

@Composable
private fun ReportTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(56.dp)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("收支报表", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111111))
    }
}

@Composable
private fun PeriodTabs(selected: ReportPeriod, onSelect: (ReportPeriod) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf(ReportPeriod.WEEK, ReportPeriod.MONTH, ReportPeriod.YEAR).forEach { p ->
            val active = p == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (active) OptionBlue else Color.Transparent)
                    .clickable { onSelect(p) }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    p.label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (active) Color.White else Slate
                )
            }
        }
    }
}

@Composable
private fun FilterBar(
    label: String,
    mode: TransactionType,
    onMode: (TransactionType) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    showArrows: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showArrows) {
            Text("‹", fontSize = 22.sp, color = Color(0xFF333333), modifier = Modifier.clickable { onPrev() }.padding(horizontal = 6.dp))
        }
        Text(label, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111111))
        if (showArrows) {
            Text("›", fontSize = 22.sp, color = Color(0xFF333333), modifier = Modifier.clickable { onNext() }.padding(horizontal = 6.dp))
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(TransactionType.EXPENSE, TransactionType.INCOME).forEach { type ->
                val active = mode == type
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (active) OptionBlue else Color.Transparent)
                        .clickable { onMode(type) }
                        .padding(horizontal = 16.dp, vertical = 3.dp)
                ) {
                    Text(
                        type.label,
                        fontSize = 12.sp,
                        color = if (active) Color.White else Slate,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(1.5.dp, shape, clip = false)
            .clip(shape)
            .background(CardWhite)
            .padding(16.dp)
    ) { content() }
}

@Composable
private fun OverviewCard(
    summary: ReportSummary,
    mode: TransactionType,
    periodText: String,
    count: Int,
    onOpenDetail: () -> Unit
) {
    val modeText = com.ledger.app.ui.i18n.I18n.tr(mode.label)
    ReportCard {
        Column {
            Row {
                OverviewItem("$periodText $modeText (CNY)", money(summary.totalCents), Modifier.weight(1f))
                OverviewItem("${com.ledger.app.ui.i18n.I18n.tr("日均")} $modeText (CNY)", money(summary.avgCents), Modifier.weight(1f))
            }
            Spacer(Modifier.height(18.dp))
            Row {
                val diff = summary.momDiffCents
                OverviewItem(
                    "${com.ledger.app.ui.i18n.I18n.tr("比上期")} $modeText (CNY)",
                    (if (diff > 0) "+" else "") + money(diff),
                    Modifier.weight(1f),
                    if (diff <= 0) IncomeGreen else Color(0xFFE0563F)
                )
                OverviewItem("${com.ledger.app.ui.i18n.I18n.tr("收支结余")} (CNY)", (if (summary.balanceCents < 0) "-" else "") + money(summary.balanceCents), Modifier.weight(1f),
                    if (summary.balanceCents >= 0) IncomeGreen else Color(0xFF111111))
            }
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF0F3F7)))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenDetail)
                    .padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(com.ledger.app.ui.i18n.I18n.entryPhrase(count, mode.label), fontSize = 10.sp, color = HintGray, modifier = Modifier.weight(1f))
                Text(com.ledger.app.ui.i18n.I18n.tr("查看明细 ›"), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PrimaryBlue)
            }
        }
    }
}

@Composable
private fun OverviewItem(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = Color(0xFF111111)) {
    Column(modifier) {
        Text(label, fontSize = 11.sp, color = HintGray)
        Spacer(Modifier.height(5.dp))
        Text(value, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TrendCard(
    title: String,
    points: List<TrendPoint>,
    mode: TransactionType,
    onOpenDetail: (TrendPoint) -> Unit
) {
    var selected by remember(points) { mutableIntStateOf(points.lastIndex.coerceAtLeast(0)) }
    ReportCard {
        Column {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111111))
            Spacer(Modifier.height(12.dp))
            TrendChart(
                points = points,
                income = mode == TransactionType.INCOME,
                selected = selected,
                onSelect = { selected = it }
            )
            val point = points.getOrNull(selected)
            if (point != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF6F9FC))
                        .clickable { onOpenDetail(point) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${com.ledger.app.ui.i18n.I18n.tr(point.label)} · ${com.ledger.app.ui.i18n.I18n.countUnit(point.count, "笔")} ${com.ledger.app.ui.i18n.I18n.tr(mode.label)} · ${money(point.amountCents)} CNY",
                        fontSize = 10.sp,
                        color = Slate,
                        modifier = Modifier.weight(1f)
                    )
                    Text(com.ledger.app.ui.i18n.I18n.tr("查看明细 ›"), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PrimaryBlue)
                }
            }
        }
    }
}

@Composable
private fun TrendChart(
    points: List<TrendPoint>,
    income: Boolean,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    if (points.isEmpty()) {
        Box(Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
            Text("暂无数据", fontSize = 12.sp, color = HintGray)
        }
        return
    }
    val safeSelected = selected.coerceIn(0, points.lastIndex)
    val maxValue = max(1L, points.maxOf { it.amountCents })
    val yMax = niceCeil(maxValue)
    val density = LocalDensity.current
    val labelPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFF999999).toArgb()
            textSize = with(density) { 9.sp.toPx() }
            typeface = Typeface.DEFAULT
        }
    }
    val tooltipPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.White.toArgb()
            textSize = with(density) { 10.sp.toPx() }
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    Box(Modifier.fillMaxWidth().height(200.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val left = 44.dp.toPx()
                        val right = 8.dp.toPx()
                        val usable = size.width - left - right
                        val step = if (points.size > 1) usable / (points.size - 1) else usable
                        onSelect(((offset.x - left) / step).toInt().coerceIn(0, points.lastIndex))
                    }
                }
        ) {
            val left = 44.dp.toPx()
            val right = 8.dp.toPx()
            val top = 12.dp.toPx()
            val bottom = 24.dp.toPx()
            val chartW = size.width - left - right
            val chartH = size.height - top - bottom
            val step = if (points.size > 1) chartW / (points.size - 1) else chartW
            val yLabels = 5
            for (i in 0..yLabels) {
                val y = top + chartH * i / yLabels
                drawLine(Color(0xFFEDF1F5), Offset(left, y), Offset(size.width - right, y), 1f)
                val value = yMax * (yLabels - i) / yLabels
                drawContext.canvas.nativeCanvas.drawText("¥${trimAmount(value)}", 0f, y + 3.dp.toPx(), labelPaint)
            }
            val pts = points.mapIndexed { i, p ->
                Offset(left + step * i, top + chartH - (p.amountCents.toFloat() / yMax) * chartH)
            }
            val line = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                pts.drop(1).forEach { lineTo(it.x, it.y) }
            }
            val fill = Path().apply {
                moveTo(pts.first().x, top + chartH)
                pts.forEach { lineTo(it.x, it.y) }
                lineTo(pts.last().x, top + chartH)
                close()
            }
            drawPath(fill, Brush.verticalGradient(listOf(Color(0x332E6BE6), Color(0x002E6BE6))))
            drawPath(line, PrimaryBlue, style = Stroke(width = 2.dp.toPx()))
            pts.forEachIndexed { i, p -> if (i % 4 == 0 || i == pts.lastIndex) drawCircle(Color(0x552E6BE6), 2.5.dp.toPx(), p) }

            val p = pts[safeSelected]
            val guideTop = top
            var dashY = guideTop
            while (dashY < top + chartH) {
                drawLine(Color(0x552E6BE6), Offset(p.x, dashY), Offset(p.x, minOf(dashY + 6.dp.toPx(), top + chartH)), 1.5f)
                dashY += 11.dp.toPx()
            }
            drawCircle(PrimaryBlue, 5.dp.toPx(), p)
            drawCircle(Color.White, 2.2.dp.toPx(), p)

            val text = "${com.ledger.app.ui.i18n.I18n.tr(points[safeSelected].label)} ${com.ledger.app.ui.i18n.I18n.tr(if (income) "收入" else "支出")} ¥${money(points[safeSelected].amountCents)}"
            val textW = tooltipPaint.measureText(text)
            val bubbleW = textW + 16.dp.toPx()
            val bubbleH = 24.dp.toPx()
            val bx = (p.x - bubbleW / 2).coerceIn(left, size.width - right - bubbleW)
            var by = p.y - bubbleH - 10.dp.toPx()
            if (by < 2.dp.toPx()) by = p.y + 10.dp.toPx()
            drawRoundRect(Color(0xFF2E6BE6), Offset(bx, by), Size(bubbleW, bubbleH), CornerRadius(7.dp.toPx()))
            drawContext.canvas.nativeCanvas.drawText(text, bx + 8.dp.toPx(), by + bubbleH / 2 + 4.dp.toPx(), tooltipPaint)

            val xLabelY = size.height - 6.dp.toPx()
            points.forEachIndexed { i, item ->
                if (i % 4 == 0 || i == points.lastIndex) {
                    val xLabel = com.ledger.app.ui.i18n.I18n.tr(item.label)
                    val tw = labelPaint.measureText(xLabel)
                    drawContext.canvas.nativeCanvas.drawText(xLabel, pts[i].x - tw / 2, xLabelY, labelPaint)
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(
    title: String,
    stats: List<CategoryStat>,
    totalCents: Long,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    income: Boolean,
    transactions: List<TransactionEntity>,
    onOpenDetail: (String, List<TransactionEntity>) -> Unit
) {
    var selected by remember(stats) { mutableIntStateOf(-1) }
    val selectedStat = stats.getOrNull(selected)
    val detailTx = remember(selectedStat, transactions) {
        if (selectedStat == null) emptyList() else transactions.filter { tx ->
            tx.category.substringBefore(" · ") == selectedStat.name ||
                categoryOf(tx.category.substringBefore(" · ")).label == selectedStat.name
        }.sortedByDescending { it.occurredAt }
    }
    ReportCard {
        Column {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111111))
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(210.dp), contentAlignment = Alignment.Center) {
                if (stats.isEmpty()) Text("暂无分类数据", fontSize = 12.sp, color = HintGray)
                else {
                    DonutChart(
                        stats = stats,
                        totalCents = totalCents,
                        modifier = Modifier.fillMaxWidth().height(210.dp),
                        selectedIndex = selected,
                        onSelect = { selected = if (selected == it) -1 else it }
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(money(totalCents), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111111))
                        Text("${selectedStat?.name ?: stats.first().name} (CNY)", fontSize = 10.sp, color = HintGray)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            val shown = if (expanded) stats else stats.take(6)
            shown.forEachIndexed { index, s ->
                CategoryRow(
                    rank = index + 1,
                    stat = s,
                    income = income,
                    selected = index == selected,
                    onClick = { selected = if (selected == index) -1 else index }
                )
            }
            if (selectedStat != null) {
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF0F3F7)))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${selectedStat.name} · ${com.ledger.app.ui.i18n.I18n.countUnit(detailTx.size, "笔明细")}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111111), modifier = Modifier.weight(1f))
                    if (detailTx.isNotEmpty()) {
                        Text(
                            "${com.ledger.app.ui.i18n.I18n.tr("全部明细")} ›",
                            fontSize = 10.sp,
                            color = PrimaryBlue,
                            modifier = Modifier.clickable { onOpenDetail(selectedStat.name, detailTx) }
                        )
                    }
                }
                detailTx.take(3).forEach { tx -> MiniTransactionRow(tx, income) }
                if (detailTx.isEmpty()) {
                    Text("该分类本期没有可展示的明细", fontSize = 10.sp, color = HintGray, modifier = Modifier.padding(vertical = 10.dp))
                }
            }
            Box(
                modifier = Modifier.fillMaxWidth().clickable { onToggleExpand() }.padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (expanded) com.ledger.app.ui.i18n.I18n.tr("收起") else com.ledger.app.ui.i18n.I18n.tr("查看更多"), fontSize = 11.sp, color = HintGray)
                    Icon(if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null, tint = HintGray, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
private fun CategoryRow(
    rank: Int,
    stat: CategoryStat,
    income: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color(0xFFF2F7FD) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(rank.toString(), fontSize = 12.sp, color = HintGray, modifier = Modifier.width(18.dp))
        Box(
            modifier = Modifier.size(34.dp).clip(CircleShape).background(stat.color.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) { Icon(categoryOf(stat.name).icon, null, tint = stat.color, modifier = Modifier.size(17.dp)) }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(stat.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF222222))
                Spacer(Modifier.width(5.dp))
                Text(com.ledger.app.ui.i18n.I18n.countUnit(stat.count, "笔"), fontSize = 9.sp, color = HintGray)
            }
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFF0F3F7))) {
                Box(Modifier.fillMaxWidth(stat.ratio.coerceIn(0.02f, 1f)).height(3.dp).clip(RoundedCornerShape(2.dp)).background(stat.color))
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text((if (income) "" else "-") + money(stat.amountCents), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111111))
            Text("›", fontSize = 12.sp, color = Color(0xFFC0C4CC))
        }
    }
}

private data class DonutLabel(val stat: CategoryStat, val midAngle: Float, val cos: Float, val sin: Float)

@Composable
private fun DonutChart(
    stats: List<CategoryStat>,
    totalCents: Long,
    modifier: Modifier = Modifier,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val growth = stats.indices.map { index ->
        animateFloatAsState(
            targetValue = if (index == selectedIndex) 1f else 0f,
            animationSpec = tween(360, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            label = "donutSector$index"
        ).value
    }
    val labels = remember(stats) {
        var start = -90f
        stats.map { stat ->
            val sweep = stat.ratio * 360f
            val mid = start + sweep / 2f
            val rad = Math.toRadians(mid.toDouble())
            DonutLabel(stat, mid, kotlin.math.cos(rad).toFloat(), kotlin.math.sin(rad).toFloat())
                .also { start += sweep }
        }.filter { it.stat.ratio >= 0.04f }.take(7)
    }
    val density = LocalDensity.current
    val namePaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFF333333).toArgb()
            textSize = with(density) { 9.sp.toPx() }
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val pctPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFF999999).toArgb()
            textSize = with(density) { 8.sp.toPx() }
            typeface = Typeface.DEFAULT
        }
    }
    Canvas(
        modifier = modifier.pointerInput(stats, selectedIndex) {
            detectTapGestures { tap ->
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = minOf(size.width, size.height) / 2f - 40.dp.toPx()
                val dist = kotlin.math.hypot((tap.x - cx).toDouble(), (tap.y - cy).toDouble()).toFloat()
                if (dist in (r - 38.dp.toPx())..(r + 38.dp.toPx())) {
                    val deg = Math.toDegrees(
                        kotlin.math.atan2((tap.y - cy).toDouble(), (tap.x - cx).toDouble())
                    ).toFloat()
                    val relative = (deg + 90f + 360f) % 360f
                    var cursor = 0f
                    var hit = -1
                    stats.forEachIndexed { index, stat ->
                        val sweep = stat.ratio * 360f
                        if (hit < 0 && relative >= cursor && relative < cursor + sweep) hit = index
                        cursor += sweep
                    }
                    if (hit >= 0) onSelect(hit)
                }
            }
        }
    ) {
        val baseStroke = 18.dp.toPx()
        val cx = size.width / 2
        val cy = size.height / 2
        val baseRadius = minOf(size.width, size.height) / 2 - 40.dp.toPx()

        fun drawSector(index: Int, selectedPass: Boolean) {
            val s = stats[index]
            val grow = growth.getOrElse(index) { 0f }
            val radius = baseRadius + 3.dp.toPx() * grow
            val stroke = baseStroke + 3.dp.toPx() * grow
            val start = -90f + stats.take(index).sumOf { (it.ratio * 360f).toDouble() }.toFloat()
            drawArc(
                color = if (selectedIndex >= 0 && index != selectedIndex) s.color.copy(alpha = 0.42f) else s.color,
                startAngle = start,
                sweepAngle = s.ratio * 360f,
                useCenter = false,
                topLeft = Offset(cx - radius, cy - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = stroke)
            )
        }
        stats.indices.filter { it != selectedIndex }.forEach { drawSector(it, false) }
        if (selectedIndex in stats.indices) drawSector(selectedIndex, true)

        fun drawLabelGroup(group: List<DonutLabel>, rightSide: Boolean) {
            if (group.isEmpty()) return
            val lineHeight = 16.dp.toPx()
            val top = 9.dp.toPx()
            val bottom = size.height - 9.dp.toPx()
            val sorted = group.sortedBy { cy + it.sin * (baseRadius + 10.dp.toPx()) }
            val ys = ArrayList<Float>(sorted.size)
            var last = Float.NEGATIVE_INFINITY
            sorted.forEach { label ->
                val desired = cy + label.sin * (baseRadius + 18.dp.toPx()) + 4.dp.toPx()
                val y = max(desired, if (last.isNaN() || last == Float.NEGATIVE_INFINITY) top else last + lineHeight)
                ys.add(y.coerceAtMost(bottom))
                last = y
            }
            val overflow = (ys.lastOrNull() ?: top) - bottom
            if (overflow > 0f) ys.indices.forEach { ys[it] -= overflow }
            if ((ys.firstOrNull() ?: top) < top) {
                val shift = top - ys.first()
                ys.indices.forEach { ys[it] += shift }
            }
            sorted.forEachIndexed { i, label ->
                val s = label.stat
                val y = ys[i]
                val arcX = cx + baseRadius * label.cos
                val arcY = cy + baseRadius * label.sin
                val pct = "%.1f%%".format(s.ratio * 100)
                val localizedName = com.ledger.app.ui.i18n.I18n.tr(s.name)
                val nameW = namePaint.measureText(localizedName)
                val pctW = pctPaint.measureText(pct)
                val gap = 3.dp.toPx()
                if (rightSide) {
                    val x = cx + baseRadius + 12.dp.toPx()
                    drawLine(
                        s.color.copy(alpha = 0.5f),
                        Offset(arcX, arcY),
                        Offset(x - 3.dp.toPx(), y - 3.dp.toPx()),
                        1.dp.toPx()
                    )
                    drawContext.canvas.nativeCanvas.drawText(localizedName, x, y, namePaint)
                    drawContext.canvas.nativeCanvas.drawText(pct, x + nameW + gap, y, pctPaint)
                } else {
                    val xEnd = cx - baseRadius - 12.dp.toPx()
                    val x = xEnd - nameW - gap - pctW
                    drawLine(
                        s.color.copy(alpha = 0.5f),
                        Offset(arcX, arcY),
                        Offset(xEnd + 3.dp.toPx(), y - 3.dp.toPx()),
                        1.dp.toPx()
                    )
                    drawContext.canvas.nativeCanvas.drawText(localizedName, x, y, namePaint)
                    drawContext.canvas.nativeCanvas.drawText(pct, x + nameW + gap, y, pctPaint)
                }
            }
        }
        drawLabelGroup(labels.filter { it.cos >= 0f }, true)
        drawLabelGroup(labels.filter { it.cos < 0f }, false)
    }
}

@Composable
private fun MonthCompareCard(
    bars: List<MonthBarStat>,
    mode: TransactionType,
    transactions: List<TransactionEntity>,
    onOpenDetail: (MonthBarStat, List<TransactionEntity>) -> Unit
) {
    var selected by remember(bars) { mutableIntStateOf(-1) }
    val selectedBar = bars.getOrNull(selected)
    val selectedTx = remember(selectedBar, transactions, mode) {
        if (selectedBar == null) emptyList() else transactions.filter {
            it.type == mode.name && it.occurredAt in selectedBar.startMillis..selectedBar.endMillis
        }.sortedByDescending { it.occurredAt }
    }
    ReportCard {
        Column {
            Text("${com.ledger.app.ui.i18n.I18n.tr("月对比")} · ${com.ledger.app.ui.i18n.I18n.tr(mode.label)}", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111111))
            Spacer(Modifier.height(14.dp))
            val maxV = max(1L, bars.maxOfOrNull { it.amountCents } ?: 1L)
            Row(
                modifier = Modifier.fillMaxWidth().height(172.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                bars.forEachIndexed { index, bar ->
                    val isSelected = selected == index
                    val emphasis by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0f,
                        animationSpec = tween(260),
                        label = "barEmphasis"
                    )
                    val baseHeight = (96.dp * (bar.amountCents.toFloat() / maxV)).coerceAtLeast(2.dp)
                    val animatedHeight by animateDpAsState(
                        targetValue = baseHeight + if (isSelected) 12.dp else 0.dp,
                        animationSpec = tween(260),
                        label = "barHeight"
                    )
                    val barWidth by animateDpAsState(
                        targetValue = 26.dp + 6.dp * emphasis,
                        animationSpec = tween(260),
                        label = "barWidth"
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selected = if (selected == index) -1 else index }
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            money(bar.amountCents),
                            fontSize = 9.sp,
                            color = if (bar.isCurrent || isSelected) PrimaryBlue else HintGray,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(barWidth)
                                .height(animatedHeight)
                                .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                                .background(
                                    when {
                                        isSelected -> PrimaryBlue
                                        bar.isCurrent -> PrimaryBlue.copy(alpha = 0.82f)
                                        else -> Color(0xFFBFD3F7)
                                    }
                                )
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            bar.label,
                            fontSize = 10.sp,
                            color = if (bar.isCurrent || isSelected) Color(0xFF111111) else HintGray,
                            fontWeight = if (bar.isCurrent || isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
            if (selectedBar != null) {
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF0F3F7)))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${com.ledger.app.ui.i18n.I18n.tr(selectedBar.label)} · ${com.ledger.app.ui.i18n.I18n.countUnit(selectedTx.size, "笔")} ${com.ledger.app.ui.i18n.I18n.tr(mode.label)} · ${money(selectedBar.amountCents)} CNY",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF111111),
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedTx.isNotEmpty()) {
                        Text(
                            "${com.ledger.app.ui.i18n.I18n.tr("全部明细")} ›",
                            fontSize = 10.sp,
                            color = PrimaryBlue,
                            modifier = Modifier.clickable { onOpenDetail(selectedBar, selectedTx) }
                        )
                    }
                }
                selectedTx.take(3).forEach { tx -> MiniTransactionRow(tx, mode == TransactionType.INCOME) }
                if (selectedTx.isEmpty()) {
                    Text("该月没有可展示的明细", fontSize = 10.sp, color = HintGray, modifier = Modifier.padding(vertical = 10.dp))
                }
            } else {
                Spacer(Modifier.height(8.dp))
                Text("点击柱状图可查看对应月份的收支明细", fontSize = 10.sp, color = HintGray)
            }
        }
    }
}

@Composable
private fun RankingCard(
    title: String,
    items: List<TransactionItem>,
    income: Boolean,
    transactions: List<TransactionEntity>,
    onOpenDetail: (String, List<TransactionEntity>) -> Unit
) {
    ReportCard {
        Column {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111111))
            Spacer(Modifier.height(6.dp))
            if (items.isEmpty()) {
                Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) { Text("本期暂无记录", fontSize = 12.sp, color = HintGray) }
            } else {
                items.take(10).forEachIndexed { i, item ->
                    RankingRow(
                        item = item,
                        income = income,
                        onClick = {
                            val tx = transactions.firstOrNull { it.id == item.id }
                            if (tx != null) onOpenDetail("${item.category} · ${item.merchant}", listOf(tx))
                        }
                    )
                    if (i != items.take(10).lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF0F2F5)))
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDetail("$title · ${com.ledger.app.ui.i18n.I18n.tr("全部记录")}", transactions) }
                        .padding(top = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${com.ledger.app.ui.i18n.I18n.tr("全部明细")} · ${com.ledger.app.ui.i18n.I18n.countUnit(transactions.size, "笔")} ›", fontSize = 11.sp, color = HintGray)
                }
            }
        }
    }
}

@Composable
private fun RankingRow(item: TransactionItem, income: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(item.color.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(categoryOf(item.category).icon, null, tint = item.color, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(item.category, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF222222))
                Spacer(Modifier.width(5.dp))
                Box(Modifier.clip(RoundedCornerShape(3.dp)).border(1.dp, PrimaryBlue.copy(alpha = 0.45f), RoundedCornerShape(3.dp)).padding(horizontal = 4.dp, vertical = 1.dp)) {
                    Text(item.source, fontSize = 8.sp, color = PrimaryBlue, maxLines = 1)
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(item.timeText, fontSize = 9.sp, color = HintGray)
        }
        Spacer(Modifier.width(6.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text((if (income) "+" else "-") + money(item.amountCents), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (income) IncomeGreen else Color(0xFF111111))
            Spacer(Modifier.height(3.dp))
            com.ledger.app.ui.i18n.RawText(item.merchant, fontSize = 9.sp, color = HintGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun buildTrend(tx: List<TransactionEntity>, range: Pair<Long, Long>, period: ReportPeriod): List<TrendPoint> {
    val cal = Calendar.getInstance().apply { timeInMillis = range.first }
    val endCal = Calendar.getInstance().apply { timeInMillis = range.second }
    if (period == ReportPeriod.YEAR) {
        return (0..11).map { m ->
            val monthCal = (cal.clone() as Calendar).apply {
                set(Calendar.MONTH, m); set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val monthEnd = (monthCal.clone() as Calendar).apply { add(Calendar.MONTH, 1); add(Calendar.MILLISECOND, -1) }
            val list = tx.filter { it.occurredAt in monthCal.timeInMillis..monthEnd.timeInMillis }
            TrendPoint(
                "${m + 1}月",
                list.sumOf { it.cnyCents },
                count = list.size,
                startMillis = monthCal.timeInMillis,
                endMillis = monthEnd.timeInMillis
            )
        }
    }
    val points = mutableListOf<TrendPoint>()
    val fmt = SimpleDateFormat("M/d", Locale.CHINA)
    var guard = 0
    while (cal.timeInMillis <= endCal.timeInMillis && guard < 400) {
        val dayStart = cal.timeInMillis
        val dayEnd = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1); add(Calendar.MILLISECOND, -1) }.timeInMillis
        val dayItems = tx.filter { it.occurredAt in dayStart..dayEnd }
        points += TrendPoint(
            fmt.format(Date(dayStart)),
            dayItems.sumOf { it.cnyCents },
            count = dayItems.size,
            startMillis = dayStart,
            endMillis = dayEnd
        )
        cal.add(Calendar.DAY_OF_YEAR, 1)
        guard++
    }
    return points
}

private fun buildCategoryStats(tx: List<TransactionEntity>, total: Long, subCategory: Boolean): List<CategoryStat> {
    if (total <= 0) return emptyList()
    return tx.groupBy { if (subCategory) it.category else it.category.substringBefore(" · ") }
        .map { (name, list) ->
            val cat = categoryOf(name)
            CategoryStat(name, list.size, list.sumOf { it.cnyCents }, list.sumOf { it.cnyCents }.toFloat() / total, cat.tint)
        }
        .sortedByDescending { it.amountCents }
}

private fun buildMonthBars(all: List<TransactionEntity>, mode: TransactionType, year: Int, month: Int): List<MonthBarStat> {
    val now = Calendar.getInstance()
    return (4 downTo 0).map { offset ->
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, year); set(Calendar.MONTH, month); set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -offset)
        }
        val m = c.get(Calendar.MONTH) + 1
        val isCurrent = offset == 0
        val monthStart = (c.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val monthEnd = (monthStart.clone() as Calendar).apply { add(Calendar.MONTH, 1); add(Calendar.MILLISECOND, -1) }
        MonthBarStat(
            label = if (isCurrent) "本月" else "${m}月",
            amountCents = all.filter {
                it.type == mode.name && it.occurredAt in monthStart.timeInMillis..monthEnd.timeInMillis
            }.sumOf { it.cnyCents },
            isCurrent = isCurrent,
            startMillis = monthStart.timeInMillis,
            endMillis = monthEnd.timeInMillis
        )
    }
}

private fun transactionItem(tx: TransactionEntity, mode: TransactionType): TransactionItem {
    val cat = categoryOf(tx.category.substringBefore(" · "))
    val fmt = SimpleDateFormat("yyyy/M/d HH:mm", Locale.CHINA)
    val source = when {
        tx.note.contains("支付宝") -> "支付宝自动记账"
        tx.note.contains("短信") -> "短信自动记账"
        tx.note.contains("微信") -> "微信自动记账"
        else -> "手动记账"
    }
    return TransactionItem(
        id = tx.id,
        category = cat.label,
        source = source,
        timeText = fmt.format(Date(tx.occurredAt)),
        merchant = tx.title.ifBlank { tx.note }.ifBlank { cat.label },
        amountCents = tx.cnyCents,
        color = cat.tint,
        income = mode == TransactionType.INCOME
    )
}

private fun money(cents: Long): String = String.format(Locale.CHINA, "%,.2f", cents / 100.0)
private fun trimAmount(value: Long): String = if (value >= 10000) String.format(Locale.CHINA, "%,d", value) else value.toString()
private fun niceCeil(value: Long): Long {
    if (value <= 0) return 1
    val magnitude = Math.pow(10.0, Math.floor(Math.log10(value.toDouble())))
    val step = magnitude / 2
    return max(1, ((value / step).toLong() + 1) * step.toLong())
}
