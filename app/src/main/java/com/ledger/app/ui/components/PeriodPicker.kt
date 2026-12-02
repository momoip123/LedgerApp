package com.ledger.app.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import com.ledger.app.ui.i18n.I18n
import com.ledger.app.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ledger.app.ui.theme.LedgerGlass
import com.ledger.app.ui.theme.Navy
import com.ledger.app.ui.theme.Slate
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val PickBlue = androidx.compose.ui.graphics.Color(0xFF00A8FF)
private val PickBg = androidx.compose.ui.graphics.Color(0xFFF3F7FB)
private val PickLine = androidx.compose.ui.graphics.Color(0xFFD8E6F5)

/** 返回某一周的周一 00:00，周一至周日为一周。 */
fun weekStartMonday(millis: Long): Long = Calendar.getInstance().apply {
    timeInMillis = millis
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
    val offset = (get(Calendar.DAY_OF_WEEK) + 5) % 7
    add(Calendar.DAY_OF_YEAR, -offset)
}.timeInMillis

fun weekEndSunday(startMillis: Long): Long = Calendar.getInstance().apply {
    timeInMillis = startMillis
    add(Calendar.DAY_OF_YEAR, 6)
    set(Calendar.HOUR_OF_DAY, 23)
    set(Calendar.MINUTE, 59)
    set(Calendar.SECOND, 59)
    set(Calendar.MILLISECOND, 999)
}.timeInMillis

@Composable
private fun PickerFrame(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 360.dp),
            shape = RoundedCornerShape(26.dp),
            color = LedgerGlass.dialogSurface,
            shadowElevation = 12.dp
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
                Spacer(Modifier.height(14.dp))
                content()
                Spacer(Modifier.height(18.dp))
                DialogActionPills(
                    cancelText = "取消",
                    confirmText = "确定",
                    onCancel = onDismiss,
                    onConfirm = onConfirm
                )
            }
        }
    }
}

@Composable
private fun YearChips(
    years: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(years, key = { it }) { year ->
            val active = year == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (active) PickBlue else PickBg)
                    .clickable { onSelect(year) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    yearLabel(year),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (active) androidx.compose.ui.graphics.Color.White else Slate
                )
            }
        }
    }
}

@Composable
fun LedgerMonthPickerDialog(
    initialYear: Int,
    initialMonth: Int,
    earliestYear: Int,
    latestYear: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    var selectedYear by remember { mutableIntStateOf(initialYear) }
    var selectedMonth by remember { mutableIntStateOf(initialMonth) }
    val years = remember(earliestYear, latestYear, initialYear) {
        val min = minOf(earliestYear, latestYear, initialYear)
        val max = maxOf(earliestYear, latestYear, initialYear)
        (min..max).toList()
    }

    PickerFrame("选择月份", onDismiss, { onConfirm(selectedYear, selectedMonth) }) {
        YearChips(years = years, selected = selectedYear, onSelect = { selectedYear = it })
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            (0 until 3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (0 until 4).forEach { col ->
                        val month = row * 4 + col
                        val active = month == selectedMonth
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) PickBlue else PickBg)
                                .clickable { selectedMonth = month },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                monthLabel(year = selectedYear, month = month),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) androidx.compose.ui.graphics.Color.White else Navy
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LedgerYearPickerDialog(
    initialYear: Int,
    earliestYear: Int,
    latestYear: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var selectedYear by remember { mutableIntStateOf(initialYear) }
    val years = remember(earliestYear, latestYear, initialYear) {
        val min = minOf(earliestYear, latestYear, initialYear)
        val max = maxOf(earliestYear, latestYear, initialYear)
        (min..max).reversed().toList()
    }

    PickerFrame("选择年份", onDismiss, { onConfirm(selectedYear) }) {
        LazyColumn(
            modifier = Modifier.heightIn(max = 300.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(years.chunked(3), key = { it.first() }) { rowYears ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowYears.forEach { year ->
                        val active = year == selectedYear
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) PickBlue else PickBg)
                                .clickable { selectedYear = year },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                yearLabel(year),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) androidx.compose.ui.graphics.Color.White else Navy
                            )
                        }
                    }
                    repeat(3 - rowYears.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
fun LedgerWeekPickerDialog(
    initialWeekStart: Long,
    earliestWeekStart: Long,
    latestWeekStart: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val minStart = minOf(earliestWeekStart, latestWeekStart, initialWeekStart)
    val maxStart = maxOf(earliestWeekStart, latestWeekStart, initialWeekStart)
    val weeks = remember(minStart, maxStart) {
        generateSequence(minStart) { it + 7 * 24 * 60 * 60 * 1000L }
            .takeWhile { it <= maxStart }
            .toList()
    }
    var selectedStart by remember { mutableLongStateOf(initialWeekStart) }
    val initialIndex = remember(initialWeekStart, weeks) {
        weeks.indexOfFirst { it == initialWeekStart }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (initialIndex - 2).coerceAtLeast(0))
    val locale = I18n.language.locale
    val fmt = remember(locale) { SimpleDateFormat("M/d", locale) }

    PickerFrame(I18n.tr("选择一周"), onDismiss, { onConfirm(selectedStart) }) {
        LazyColumn(
            state = listState,
            modifier = Modifier.heightIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(weeks, key = { it }) { start ->
                val end = weekEndSunday(start)
                val active = start == selectedStart
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) PickBlue else PickBg)
                        .clickable { selectedStart = start }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${fmt.format(Date(start))} - ${fmt.format(Date(end))}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) androidx.compose.ui.graphics.Color.White else Navy,
                        modifier = Modifier.weight(1f)
                    )
                    if (active) Text(I18n.tr("已选择"), fontSize = 11.sp, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f))
                }
            }
        }
    }
}

private fun yearLabel(year: Int): String =
    if (I18n.isChinese) "${year}年" else year.toString()

private fun monthLabel(year: Int, month: Int): String {
    val locale = I18n.language.locale
    val date = Calendar.getInstance().apply {
        set(year, month, 1, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.time
    return SimpleDateFormat("MMM", locale).format(date)
}
