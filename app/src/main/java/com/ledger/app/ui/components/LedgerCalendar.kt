package com.ledger.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ledger.app.ui.i18n.I18n
import com.ledger.app.ui.i18n.RawText
import com.ledger.app.ui.i18n.Text
import com.ledger.app.ui.theme.Blue
import com.ledger.app.ui.theme.Navy
import com.ledger.app.ui.theme.Slate
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val WeekChinese = listOf("一", "二", "三", "四", "五", "六", "日")
private val WeekEnglish = listOf("M", "T", "W", "T", "F", "S", "S")
private val RangeBand = Color(0xFFCFE4F7)
private val ArrowBg = Color(0xFFF0F7FD)
private val GridLine = Color(0x160F2A44)
private val DialogBgTop = Color(0xFFF4FBFF)
private val DialogBgBottom = Color(0xFFEEFAF5)
private val CalendarLocale: Locale
    get() = if (I18n.isChinese) Locale.CHINA else Locale.US

private data class DayCell(val millis: Long, val day: Int)
private data class MonthGrid(val year: Int, val month: Int, val rows: List<List<DayCell?>>)

private fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
    timeInMillis = millis
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun monthGrid(year: Int, month: Int): MonthGrid {
    val cal = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val leading = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val cells = mutableListOf<DayCell?>()
    repeat(leading) { cells += null }
    repeat(days) { index ->
        cells += DayCell(startOfDay(cal.timeInMillis), index + 1)
        cal.add(Calendar.DAY_OF_MONTH, 1)
    }
    while (cells.size % 7 != 0) cells += null
    return MonthGrid(year, month, cells.chunked(7))
}

private fun monthLabel(year: Int, month: Int): String {
    return if (I18n.isChinese) "${year}年${month + 1}月"
    else SimpleDateFormat("MMM yyyy", CalendarLocale).format(monthDate(year, month))
}

private fun fullDateLabel(millis: Long): String {
    return if (I18n.isChinese) {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        "${c.get(Calendar.YEAR)}年${c.get(Calendar.MONTH) + 1}月${c.get(Calendar.DAY_OF_MONTH)}日"
    } else {
        SimpleDateFormat("MMM d, yyyy", CalendarLocale).format(Date(millis))
    }
}

private fun monthDate(year: Int, month: Int): Date = Calendar.getInstance().apply {
    clear()
    set(Calendar.YEAR, year)
    set(Calendar.MONTH, month)
    set(Calendar.DAY_OF_MONTH, 1)
}.time

private fun weekLabels(): List<String> = if (I18n.isChinese) WeekChinese else WeekEnglish

@Composable
fun LedgerDatePickerDialog(
    initialMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var selected by remember(initialMillis) { mutableStateOf(startOfDay(initialMillis)) }
    val initialCal = remember(initialMillis) { Calendar.getInstance().apply { timeInMillis = initialMillis } }
    var year by remember(initialMillis) { mutableStateOf(initialCal.get(Calendar.YEAR)) }
    var month by remember(initialMillis) { mutableStateOf(initialCal.get(Calendar.MONTH)) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = true)
    ) {
        Column(
            modifier = Modifier
                .width(350.dp)
                .heightIn(max = 700.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(DialogBgTop, DialogBgBottom)))
                .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(28.dp))
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 12.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("选择日期", fontSize = 10.sp, color = Slate)
                    Spacer(Modifier.height(3.dp))
                    RawText(
                        fullDateLabel(selected),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Navy,
                        maxLines = 1
                    )
                }
                RoundArrow(Icons.Filled.KeyboardArrowLeft, "上一月") {
                    val day = Calendar.getInstance().apply { timeInMillis = selected }.get(Calendar.DAY_OF_MONTH)
                    shiftMonth(year, month, -1) { y, m ->
                        year = y
                        month = m
                        selected = dateInMonth(y, m, day)
                    }
                }
                Spacer(Modifier.width(6.dp))
                RoundArrow(Icons.Filled.KeyboardArrowRight, "下一月") {
                    val day = Calendar.getInstance().apply { timeInMillis = selected }.get(Calendar.DAY_OF_MONTH)
                    shiftMonth(year, month, 1) { y, m ->
                        year = y
                        month = m
                        selected = dateInMonth(y, m, day)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            WeekHeader()
            CalendarMonth(
                grid = monthGrid(year, month),
                selectedStart = selected,
                selectedEnd = null,
                cellHeight = 44.dp,
                onPick = { selected = it }
            )
            Actions(
                onCancel = onDismiss,
                onConfirm = { onConfirm(selected) }
            )
        }
    }
}

@Composable
fun LedgerDateRangePickerDialog(
    initialStart: Long,
    initialEnd: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long, Long) -> Unit
) {
    var start by remember(initialStart, initialEnd) { mutableStateOf<Long?>(null) }
    var end by remember(initialStart, initialEnd) { mutableStateOf<Long?>(null) }
    val anchorSource = initialStart.takeIf { it > 0 } ?: System.currentTimeMillis()
    val initialCal = remember(anchorSource) { Calendar.getInstance().apply { timeInMillis = anchorSource } }
    var year by remember(anchorSource) { mutableStateOf(initialCal.get(Calendar.YEAR)) }
    var month by remember(anchorSource) { mutableStateOf(initialCal.get(Calendar.MONTH)) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = true)
    ) {
        Column(
            modifier = Modifier
                .width(350.dp)
                .heightIn(max = 800.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(DialogBgTop, DialogBgBottom)))
                .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(28.dp))
                .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 12.dp)
                .verticalScroll(rememberScrollState())
        ) {
            val second = nextMonth(year, month)
            Text("选择日期", fontSize = 10.sp, color = Slate)
            Spacer(Modifier.height(4.dp))
            RawText(
                rangeHeadline(start, end, year, month),
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Navy,
                letterSpacing = (-0.3).sp,
                maxLines = 1
            )
            Spacer(Modifier.height(12.dp))
            MonthHeader(year, month, { shiftMonth(year, month, -1) { y, m -> year = y; month = m } }) {
                shiftMonth(year, month, 1) { y, m -> year = y; month = m }
            }
            WeekHeader()
            CalendarMonth(
                grid = monthGrid(year, month),
                selectedStart = start,
                selectedEnd = end,
                cellHeight = 44.dp
            ) { day ->
                pickRangeDay(day, start, end, onStart = { start = it; end = null }) { s, e ->
                    start = s
                    end = e
                }
            }
            Spacer(Modifier.height(10.dp))
            RawText(
                monthLabel(second.first, second.second),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Navy
            )
            Spacer(Modifier.height(6.dp))
            WeekHeader()
            CalendarMonth(
                grid = monthGrid(second.first, second.second),
                selectedStart = start,
                selectedEnd = end,
                cellHeight = 44.dp
            ) { day ->
                pickRangeDay(day, start, end, onStart = { start = it; end = null }) { s, e ->
                    start = s
                    end = e
                }
            }
            Spacer(Modifier.height(6.dp))
            Actions(
                onCancel = onDismiss,
                enabled = start != null,
                onConfirm = {
                    val s = start
                    if (s != null) onConfirm(s, end ?: s)
                }
            )
        }
    }
}

@Composable
fun LedgerDateRangeFieldsDialog(
    initialStart: Long,
    initialEnd: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long, Long) -> Unit
) {
    val fallback = startOfDay(System.currentTimeMillis())
    var start by remember(initialStart, initialEnd) {
        mutableStateOf(initialStart.takeIf { it > 0 }?.let(::startOfDay) ?: fallback)
    }
    var end by remember(initialStart, initialEnd) {
        mutableStateOf(initialEnd.takeIf { it > 0 }?.let(::startOfDay) ?: start)
    }
    var editing by remember { mutableStateOf<Int?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = true)
    ) {
        Column(
            modifier = Modifier
                .width(350.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(DialogBgTop, DialogBgBottom)))
                .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(28.dp))
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 12.dp)
        ) {
            Text("选择日期", fontSize = 10.sp, color = Slate)
            Spacer(Modifier.height(4.dp))
            RawText(
                "分别选择起始日期和终止日期",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Navy,
                maxLines = 1
            )
            Spacer(Modifier.height(14.dp))
            DateField("起始日期", fullDateLabel(start)) { editing = 0 }
            Spacer(Modifier.height(10.dp))
            DateField("终止日期", fullDateLabel(end)) { editing = 1 }
            Actions(
                onCancel = onDismiss,
                onConfirm = { onConfirm(start, end) }
            )
        }
    }

    when (editing) {
        0 -> LedgerDatePickerDialog(
            initialMillis = start,
            onDismiss = { editing = null },
            onConfirm = { picked ->
                start = picked
                if (end < start) end = start
                editing = null
            }
        )
        1 -> LedgerDatePickerDialog(
            initialMillis = end,
            onDismiss = { editing = null },
            onConfirm = { picked ->
                end = picked
                if (start > end) start = end
                editing = null
            }
        )
    }
}

@Composable
private fun DateField(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.9f))
            .border(1.dp, Color(0xFFD8E6F5), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 10.sp, color = Slate)
            Spacer(Modifier.height(3.dp))
            RawText(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Navy, maxLines = 1)
        }
        Icon(
            Icons.Filled.KeyboardArrowDown,
            contentDescription = label,
            tint = Blue,
            modifier = Modifier.size(16.dp)
        )
    }
}

private fun shortDate(millis: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = millis }
    return if (I18n.isChinese) "${c.get(Calendar.MONTH) + 1}月${c.get(Calendar.DAY_OF_MONTH)}日"
    else SimpleDateFormat("MMM d", CalendarLocale).format(Date(millis))
}

private fun rangeHeadline(start: Long?, end: Long?, year: Int, month: Int): String {
    if (start == null) return monthLabel(year, month)
    val startCal = Calendar.getInstance().apply { timeInMillis = start }
    val endCal = end?.let { Calendar.getInstance().apply { timeInMillis = it } }
    return when {
        endCal == null -> fullDateLabel(start)
        startCal.get(Calendar.YEAR) == endCal.get(Calendar.YEAR) && startCal.get(Calendar.MONTH) == endCal.get(Calendar.MONTH) ->
            "${fullDateLabel(start)} - ${startCal.get(Calendar.DAY_OF_MONTH).let { endCal.get(Calendar.DAY_OF_MONTH) }}日"
        else -> "${fullDateLabel(start)} - ${shortDate(end)}"
    }
}

private fun pickRangeDay(
    day: Long,
    start: Long?,
    end: Long?,
    onStart: (Long) -> Unit,
    onRange: (Long, Long) -> Unit
) {
    if (start == null || end != null) {
        onStart(day)
    } else {
        if (day < start) onStart(day) else onRange(start, day)
    }
}

private fun dateInMonth(year: Int, month: Int, preferredDay: Int): Long {
    val cal = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val day = preferredDay.coerceAtMost(cal.getActualMaximum(Calendar.DAY_OF_MONTH))
    cal.set(Calendar.DAY_OF_MONTH, day)
    return startOfDay(cal.timeInMillis)
}

private fun shiftMonth(year: Int, month: Int, delta: Int, apply: (Int, Int) -> Unit) {
    val cal = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, delta)
    }
    apply(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
}

private fun nextMonth(year: Int, month: Int): Pair<Int, Int> {
    val cal = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, 1)
    }
    return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
}

@Composable
private fun MonthHeader(year: Int, month: Int, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        RawText(
            monthLabel(year, month),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Navy,
            modifier = Modifier.weight(1f)
        )
        RoundArrow(Icons.Filled.KeyboardArrowLeft, onClick = onPrev)
        Spacer(Modifier.width(6.dp))
        RoundArrow(Icons.Filled.KeyboardArrowRight, onClick = onNext)
    }
}

@Composable
private fun RoundArrow(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String? = null, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(ArrowBg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = Navy, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun WeekHeader() {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        weekLabels().forEach { label ->
            RawText(
                label,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                color = Slate.copy(alpha = 0.75f),
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
    Box(Modifier.fillMaxWidth().height(0.6.dp).background(GridLine))
}

@Composable
private fun CalendarMonth(
    grid: MonthGrid,
    selectedStart: Long?,
    selectedEnd: Long?,
    cellHeight: androidx.compose.ui.unit.Dp,
    onPick: (Long) -> Unit
) {
    Column {
        grid.rows.forEach { row ->
            val active = row.map { cell ->
                cell != null && selectedStart != null && selectedEnd != null &&
                    cell.millis >= selectedStart && cell.millis <= selectedEnd
            }
            Row(modifier = Modifier.fillMaxWidth().height(cellHeight)) {
                row.forEachIndexed { index, cell ->
                    val isActive = active[index]
                    val prevActive = index > 0 && active[index - 1]
                    val nextActive = index < 6 && active[index + 1]
                    val shape = RoundedCornerShape(
                        topStart = if (!prevActive) cellHeight / 2 else 0.dp,
                        bottomStart = if (!prevActive) cellHeight / 2 else 0.dp,
                        topEnd = if (!nextActive) cellHeight / 2 else 0.dp,
                        bottomEnd = if (!nextActive) cellHeight / 2 else 0.dp
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(cellHeight)
                            .clip(shape)
                            .background(if (isActive) RangeBand else Color.Transparent)
                            .drawBehind {
                                drawLine(GridLine, Offset(0f, size.height), Offset(size.width, size.height), 0.8f)
                                if (index < 6) drawLine(GridLine, Offset(size.width, 0f), Offset(size.width, size.height), 0.8f)
                            }
                            .clickable(enabled = cell != null) { cell?.let { onPick(it.millis) } },
                        contentAlignment = Alignment.Center
                    ) {
                        if (cell != null) {
                            val isEdge = cell.millis == selectedStart || cell.millis == selectedEnd
                            Box(
                                modifier = Modifier
                                    .size(cellHeight * 0.78f)
                                    .clip(CircleShape)
                                    .background(if (isEdge) Blue else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                RawText(
                                    cell.day.toString(),
                                    fontSize = 14.sp,
                                    fontWeight = if (isEdge) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isEdge) Color.White else Navy,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Actions(
    onCancel: () -> Unit,
    enabled: Boolean = true,
    onConfirm: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onCancel) {
            Text("取消", fontSize = 13.sp, color = Slate)
        }
        Spacer(Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .height(38.dp)
                .clip(RoundedCornerShape(50))
                .background(if (enabled) Blue else Blue.copy(alpha = 0.35f))
                .clickable(enabled = enabled, onClick = onConfirm)
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("确定", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}
