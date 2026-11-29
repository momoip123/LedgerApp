package com.ledger.app.ui.screens.stats

import android.graphics.Paint
import android.graphics.Typeface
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.absoluteValue
import kotlin.math.max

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

private data class TrendPoint(val label: String, val amountCents: Long)

private data class CategoryStat(
    val name: String,
    val count: Int,
    val amountCents: Long,
    val ratio: Float,
    val color: Color
)

private data class TransactionItem(
    val category: String,
    val source: String,
    val timeText: String,
    val merchant: String,
    val amountCents: Long,
    val color: Color,
    val income: Boolean
)

private data class MonthBarStat(val label: String, val amountCents: Long, val isCurrent: Boolean)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    state: LedgerState,
    onScrolledChange: (Boolean) -> Unit = {},
    onBack: () -> Unit = {}
) {
    val calendar = remember { Calendar.getInstance() }
    var period by remember { mutableStateOf(ReportPeriod.MONTH) }
    var mode by remember { mutableStateOf(TransactionType.EXPENSE) }
    var year by remember { mutableIntStateOf(calendar.get(Calendar.YEAR)) }
    var month by remember { mutableIntStateOf(calendar.get(Calendar.MONTH)) }
    var customStart by remember { mutableLongStateOf(0L) }
    var customEnd by remember { mutableLongStateOf(0L) }
    var showRangePicker by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var subCategory by remember { mutableStateOf(false) }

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
                val end = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
                }
                val start = (end.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -6); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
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

    val periodLabel = when (period) {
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
    }

    val trendTitle = when (period) {
        ReportPeriod.WEEK -> "近7天${mode.label}趋势"
        ReportPeriod.YEAR -> "${year}年${mode.label}趋势"
        ReportPeriod.MONTH -> "${month + 1}月${mode.label}趋势"
        ReportPeriod.CUSTOM -> "${mode.label}趋势"
    }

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
    val categoryStats = remember(filtered, totalCents, subCategory) { buildCategoryStats(filtered, totalCents, subCategory) }
    val monthBars = remember(state.transactions, mode, year, month) { buildMonthBars(state.transactions, mode, year, month) }
    val ranking = remember(filtered) {
        filtered.sortedByDescending { it.cnyCents }.map { transactionItem(it, mode) }
    }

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
                    if (month == 0) { month = 11; year -= 1 } else month -= 1
                } else if (period == ReportPeriod.YEAR) year -= 1
                else if (period == ReportPeriod.WEEK) { /* 周报跟随最近 7 天 */ }
            },
            onNext = {
                if (period == ReportPeriod.MONTH) {
                    if (month == 11) { month = 0; year += 1 } else month += 1
                } else if (period == ReportPeriod.YEAR) year += 1
                else if (period == ReportPeriod.WEEK) { /* 周报跟随最近 7 天 */ }
            },
            showArrows = period != ReportPeriod.CUSTOM
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { OverviewCard(summary = summary, mode = mode) }
            item { TrendCard(title = trendTitle, points = trend, mode = mode) }
            item {
                CategoryCard(
                    title = "${summary.titlePrefix}${mode.label}分类构成",
                    stats = categoryStats,
                    totalCents = totalCents,
                    expanded = categoryExpanded,
                    onToggleExpand = { categoryExpanded = !categoryExpanded },
                    income = mode == TransactionType.INCOME,
                    subCategory = subCategory,
                    onSubCategory = { subCategory = it; categoryExpanded = false }
                )
            }
            item { MonthCompareCard(bars = monthBars, mode = mode) }
            item {
                RankingCard(
                    title = "${year}年${if (period == ReportPeriod.MONTH) "${month + 1}月" else summary.titlePrefix}${mode.label}排行",
                    items = ranking,
                    income = mode == TransactionType.INCOME
                )
            }
        }
    }

    if (showRangePicker) {
        val endDefault = remember {
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
            }.timeInMillis
        }
        val startDefault = remember {
            (Calendar.getInstance().apply { timeInMillis = endDefault }).apply {
                add(Calendar.DAY_OF_YEAR, -14); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = if (customStart > 0) customStart else startDefault,
            initialSelectedEndDateMillis = if (customEnd > 0) customEnd else endDefault,
            initialDisplayedMonthMillis = if (customStart > 0) customStart else startDefault
        )
        var quickDays by remember { mutableIntStateOf(15) }
        Dialog(
            onDismissRequest = { showRangePicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                tonalElevation = 2.dp
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("选择日期范围", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111111))
                            Text("自定义报表统计区间", fontSize = 11.sp, color = HintGray)
                        }
                        Box(
                            modifier = Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFF2F5F9)).clickable { showRangePicker = false },
                            contentAlignment = Alignment.Center
                        ) { Text("×", fontSize = 16.sp, color = Slate) }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(7 to "近7天", 15 to "近15天", 30 to "近30天").forEach { (days, label) ->
                            val active = quickDays == days
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (active) OptionBlue else Color(0xFFF2F5F9))
                                    .clickable {
                                        quickDays = days
                                        val end = endDefault
                                        val start = (Calendar.getInstance().apply { timeInMillis = end }).apply {
                                            add(Calendar.DAY_OF_YEAR, -(days - 1))
                                            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                                        }.timeInMillis
                                        rangeState.setSelection(start, end)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (active) Color.White else Slate)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    DateRangePicker(
                        state = rangeState,
                        modifier = Modifier.fillMaxWidth().height(430.dp),
                        showModeToggle = false,
                        colors = DatePickerDefaults.colors(
                            selectedDayContainerColor = OptionBlue,
                            dayInSelectionRangeContainerColor = OptionBlue.copy(alpha = 0.18f),
                            todayDateBorderColor = OptionBlue
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { showRangePicker = false }) { Text("取消", color = HintGray) }
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(OptionBlue)
                                .clickable {
                                    val sMillis = rangeState.selectedStartDateMillis
                                    val eMillis = rangeState.selectedEndDateMillis
                                    if (sMillis != null && eMillis != null) {
                                        customStart = sMillis
                                        customEnd = eMillis + 86_399_999L
                                        period = ReportPeriod.CUSTOM
                                    }
                                    showRangePicker = false
                                }
                                .padding(horizontal = 18.dp, vertical = 9.dp)
                        ) { Text("确定", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(56.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.9f))
                .clickable { onBack() },
            contentAlignment = Alignment.Center
        ) { Text("‹", fontSize = 24.sp, color = Color(0xFF333333), fontWeight = FontWeight.SemiBold) }
        Spacer(Modifier.width(10.dp))
        Text("收支报表", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111111))
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .shadow(2.dp, RoundedCornerShape(50))
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.96f))
                .clickable { }
                .padding(horizontal = 13.dp, vertical = 7.dp)
        ) { Text("订阅设置", fontSize = 12.sp, color = Color(0xFF333333), fontWeight = FontWeight.Medium) }
    }
}

@Composable
private fun PeriodTabs(selected: ReportPeriod, onSelect: (ReportPeriod) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(50))
            .background(OptionTrack)
            .padding(4.dp)
    ) {
        ReportPeriod.entries.forEach { p ->
            val active = p == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (active) OptionBlue else Color.White)
                    .clickable { onSelect(p) }
                    .padding(vertical = 8.dp),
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
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(OptionTrack)
                .padding(3.dp)
        ) {
            listOf(TransactionType.EXPENSE, TransactionType.INCOME).forEach { type ->
                val active = mode == type
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (active) OptionBlue else Color.White)
                        .clickable { onMode(type) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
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
private fun OverviewCard(summary: ReportSummary, mode: TransactionType) {
    ReportCard {
        Column {
            Row {
                OverviewItem("${summary.titlePrefix}${mode.label}(元)", money(summary.totalCents), Modifier.weight(1f))
                OverviewItem("日均${mode.label}(元)", money(summary.avgCents), Modifier.weight(1f))
            }
            Spacer(Modifier.height(18.dp))
            Row {
                val diff = summary.momDiffCents
                OverviewItem(
                    "比上期${mode.label}(元)",
                    (if (diff > 0) "+" else "") + money(diff),
                    Modifier.weight(1f),
                    if (diff <= 0) IncomeGreen else Color(0xFFE0563F)
                )
                OverviewItem("收支结余(元)", (if (summary.balanceCents < 0) "-" else "") + money(summary.balanceCents), Modifier.weight(1f),
                    if (summary.balanceCents >= 0) IncomeGreen else Color(0xFF111111))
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
private fun TrendCard(title: String, points: List<TrendPoint>, mode: TransactionType) {
    ReportCard {
        Column {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111111))
            Spacer(Modifier.height(12.dp))
            TrendChart(points = points, income = mode == TransactionType.INCOME)
        }
    }
}

@Composable
private fun TrendChart(points: List<TrendPoint>, income: Boolean) {
    if (points.isEmpty()) {
        Box(Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
            Text("暂无数据", fontSize = 12.sp, color = HintGray)
        }
        return
    }
    var selected by remember(points) { mutableIntStateOf(points.lastIndex) }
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
                        selected = ((offset.x - left) / step).toInt().coerceIn(0, points.lastIndex)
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

            val p = pts[selected]
            val guideTop = top
            var dashY = guideTop
            while (dashY < top + chartH) {
                drawLine(Color(0x552E6BE6), Offset(p.x, dashY), Offset(p.x, minOf(dashY + 6.dp.toPx(), top + chartH)), 1.5f)
                dashY += 11.dp.toPx()
            }
            drawCircle(PrimaryBlue, 5.dp.toPx(), p)
            drawCircle(Color.White, 2.2.dp.toPx(), p)

            val text = "${points[selected].label} ${if (income) "收入" else "支出"} ¥${money(points[selected].amountCents)}"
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
                    val tw = labelPaint.measureText(item.label)
                    drawContext.canvas.nativeCanvas.drawText(item.label, pts[i].x - tw / 2, xLabelY, labelPaint)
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
    subCategory: Boolean,
    onSubCategory: (Boolean) -> Unit
) {
    ReportCard {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111111), modifier = Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(OptionTrack)
                        .padding(3.dp)
                ) {
                    listOf("主分类" to false, "子分类" to true).forEach { (label, isSub) ->
                        val active = subCategory == isSub
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (active) OptionBlue else Color.White)
                                .clickable { onSubCategory(isSub) }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(label, fontSize = 10.sp, color = if (active) Color.White else Slate, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(210.dp), contentAlignment = Alignment.Center) {
                if (stats.isEmpty()) Text("暂无分类数据", fontSize = 12.sp, color = HintGray)
                else {
                    DonutChart(stats = stats, totalCents = totalCents, modifier = Modifier.fillMaxWidth().height(210.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(money(totalCents), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111111))
                        Text("${stats.first().name} (元)", fontSize = 10.sp, color = HintGray)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            val shown = if (expanded) stats else stats.take(6)
            shown.forEachIndexed { index, s -> CategoryRow(index + 1, s, income) }
            Box(
                modifier = Modifier.fillMaxWidth().clickable { onToggleExpand() }.padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (expanded) "收起" else "查看更多", fontSize = 11.sp, color = HintGray)
                    Icon(if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null, tint = HintGray, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
private fun CategoryRow(rank: Int, stat: CategoryStat, income: Boolean) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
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
                Text("${stat.count}笔", fontSize = 9.sp, color = HintGray)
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

@Composable
private fun DonutChart(stats: List<CategoryStat>, totalCents: Long, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val paint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFF777777).toArgb()
            textSize = with(density) { 9.sp.toPx() }
            typeface = Typeface.DEFAULT
        }
    }
    Canvas(modifier) {
        val stroke = 20.dp.toPx()
        val cx = size.width / 2
        val cy = size.height / 2
        val r = minOf(size.width, size.height) / 2 - 44.dp.toPx()
        var start = -90f
        stats.forEach { s ->
            val sweep = s.ratio * 360f
            drawArc(
                color = s.color,
                startAngle = start + 1.5f,
                sweepAngle = max(1f, sweep - 3f),
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2, r * 2),
                style = Stroke(width = stroke)
            )
            start += sweep
        }
        var labelStart = -90f
        stats.filter { it.ratio >= 0.03f }.forEach { s ->
            val mid = labelStart + s.ratio * 180f
            val rad = Math.toRadians(mid.toDouble())
            val sx = cx + (r * kotlin.math.cos(rad)).toFloat()
            val sy = cy + (r * kotlin.math.sin(rad)).toFloat()
            val ex = cx + ((r + 10.dp.toPx()) * kotlin.math.cos(rad)).toFloat()
            val ey = cy + ((r + 10.dp.toPx()) * kotlin.math.sin(rad)).toFloat()
            drawLine(s.color, Offset(sx, sy), Offset(ex, ey), 1f)
            val text = "${s.name} ${"%.1f".format(s.ratio * 100)}%"
            val tw = paint.measureText(text)
            val tx = (if (kotlin.math.cos(rad) >= 0) ex + 2.dp.toPx() else ex - tw - 2.dp.toPx())
                .coerceIn(2.dp.toPx(), size.width - tw - 2.dp.toPx())
            drawContext.canvas.nativeCanvas.drawText(text, tx, ey + 3.dp.toPx(), paint)
            labelStart += s.ratio * 360f
        }
    }
}

@Composable
private fun MonthCompareCard(bars: List<MonthBarStat>, mode: TransactionType) {
    ReportCard {
        Column {
            Text("月${mode.label}对比", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111111))
            Spacer(Modifier.height(14.dp))
            val maxV = max(1L, bars.maxOfOrNull { it.amountCents } ?: 1L)
            Row(
                modifier = Modifier.fillMaxWidth().height(160.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                bars.forEach { bar ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text(money(bar.amountCents), fontSize = 9.sp, color = if (bar.isCurrent) PrimaryBlue else HintGray, maxLines = 1)
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(26.dp)
                                .height((96.dp * (bar.amountCents.toFloat() / maxV)).coerceAtLeast(2.dp))
                                .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                                .background(if (bar.isCurrent) PrimaryBlue else Color(0xFFBFD3F7))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(bar.label, fontSize = 10.sp, color = if (bar.isCurrent) Color(0xFF111111) else HintGray, fontWeight = if (bar.isCurrent) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
    }
}

@Composable
private fun RankingCard(title: String, items: List<TransactionItem>, income: Boolean) {
    ReportCard {
        Column {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111111))
            Spacer(Modifier.height(6.dp))
            if (items.isEmpty()) {
                Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) { Text("本期暂无记录", fontSize = 12.sp, color = HintGray) }
            } else {
                items.take(10).forEachIndexed { i, item ->
                    RankingRow(item, income)
                    if (i != items.take(10).lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF0F2F5)))
                }
                Box(Modifier.fillMaxWidth().clickable { }.padding(top = 10.dp), contentAlignment = Alignment.Center) {
                    Text("全部排行 ›", fontSize = 11.sp, color = HintGray)
                }
            }
        }
    }
}

@Composable
private fun RankingRow(item: TransactionItem, income: Boolean) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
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
            Text(item.merchant, fontSize = 9.sp, color = HintGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun buildTrend(tx: List<TransactionEntity>, range: Pair<Long, Long>, period: ReportPeriod): List<TrendPoint> {
    val cal = Calendar.getInstance().apply { timeInMillis = range.first }
    val endCal = Calendar.getInstance().apply { timeInMillis = range.second }
    if (period == ReportPeriod.YEAR) {
        return (0..11).map { m ->
            val monthCal = Calendar.getInstance().apply { timeInMillis = range.first; set(Calendar.MONTH, m); set(Calendar.DAY_OF_MONTH, 1) }
            TrendPoint("${m + 1}月", tx.filter {
                val c = Calendar.getInstance().apply { timeInMillis = it.occurredAt }
                c.get(Calendar.MONTH) == m && c.get(Calendar.YEAR) == cal.get(Calendar.YEAR)
            }.sumOf { it.cnyCents })
        }
    }
    val points = mutableListOf<TrendPoint>()
    val fmt = SimpleDateFormat("M/d", Locale.CHINA)
    var guard = 0
    while (cal.timeInMillis <= endCal.timeInMillis && guard < 400) {
        val dayStart = cal.timeInMillis
        val dayEnd = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1); add(Calendar.MILLISECOND, -1) }.timeInMillis
        points += TrendPoint(fmt.format(Date(dayStart)), tx.filter { it.occurredAt in dayStart..dayEnd }.sumOf { it.cnyCents })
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
        MonthBarStat(
            label = if (isCurrent) "本月" else "${m}月",
            amountCents = all.filter {
                it.type == mode.name && run {
                    val t = Calendar.getInstance().apply { timeInMillis = it.occurredAt }
                    t.get(Calendar.YEAR) == c.get(Calendar.YEAR) && t.get(Calendar.MONTH) == c.get(Calendar.MONTH)
                }
            }.sumOf { it.cnyCents },
            isCurrent = isCurrent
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
