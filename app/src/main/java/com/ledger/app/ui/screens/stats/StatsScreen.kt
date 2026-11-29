package com.ledger.app.ui.screens.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.ledger.app.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledger.app.data.model.categoryOf
import com.ledger.app.data.model.formatAmount
import com.ledger.app.ui.LedgerState
import com.ledger.app.ui.components.LedgerCard
import com.ledger.app.ui.components.TopContentInset
import com.ledger.app.ui.theme.LedgerGlass
import com.ledger.app.ui.theme.AppBg
import com.ledger.app.ui.theme.Navy
import com.ledger.app.ui.theme.Slate
import com.ledger.app.ui.theme.SurfaceWhite

@Composable
fun StatsScreen(state: LedgerState, onScrolledChange: (Boolean) -> Unit = {}) {
    val total = state.categoryTotals.values.sum()
    val slices = state.categoryTotals.entries
        .sortedByDescending { it.value }
        .filter { it.value > 0 }

    val scrollState = rememberScrollState()
    val thresholdPx = with(LocalDensity.current) { 24.dp.roundToPx() }
    val scrolled by remember(thresholdPx) { derivedStateOf { scrollState.value > thresholdPx } }
    LaunchedEffect(scrolled) { onScrolledChange(scrolled) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 156.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 顶部留出标题区高度：内容从这里开始，向上滚动时会滑入渐进模糊区
        Spacer(Modifier.height(132.dp))
        LedgerCard {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("总消费 · CNY", fontSize = 11.sp, color = Slate)
                        Spacer(Modifier.height(2.dp))
                        Text(formatAmount(total), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(AppBg)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("本月", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Navy)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (total <= 0) {
                        Text("本月还没有支出，记一笔后这里会出现分类占比。", fontSize = 12.sp, color = Slate, textAlign = TextAlign.Center)
                    } else {
                        DonutChart(
                            slices = slices.map { categoryOf(it.key).tint to it.value.toFloat() },
                            modifier = Modifier.size(190.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                LegendGrid(state = state, total = total)
            }
        }

        LedgerCard {
            Column {
                Text("月度趋势", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
                Spacer(Modifier.height(14.dp))
                TrendBars(state = state)
                Spacer(Modifier.height(6.dp))
                Text(
                    "按本机账目实时统计 · 单位为人民币",
                    fontSize = 10.sp,
                    color = Slate,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun DonutChart(slices: List<Pair<Color, Float>>, modifier: Modifier = Modifier) {
    val total = slices.sumOf { it.second.toDouble() }.toFloat()
    Canvas(modifier = modifier) {
        val stroke = 30.dp.toPx()
        val inset = stroke / 2
        var start = -90f
        slices.forEach { (color, value) ->
            val sweep = if (total <= 0f) 0f else (value / total) * 360f
            val drawSweep = if (sweep > 1.2f) sweep - 1.2f else sweep
            drawArc(
                color = color,
                startAngle = start,
                sweepAngle = drawSweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(width = stroke)
            )
            start += sweep
        }
    }
}

@Composable
private fun LegendGrid(state: LedgerState, total: Long) {
    val entries = state.categoryTotals.entries.sortedByDescending { it.value }.filter { it.value > 0 }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        entries.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { entry ->
                    val percent = if (total <= 0) 0 else Math.round(entry.value * 100.0 / total).toInt()
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(AppBg)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(categoryOf(entry.key).tint)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text("${entry.key} $percent%", fontSize = 11.sp, color = Navy, fontWeight = FontWeight.Medium)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun TrendBars(state: LedgerState) {
    val max = state.trend.maxOfOrNull { it.expenseCents } ?: 0L
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        state.trend.forEach { point ->
            val ratio = if (max <= 0) 0.06f else (point.expenseCents.toFloat() / max).coerceAtLeast(0.06f)
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((96 * ratio).dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Navy)
                )
                Spacer(Modifier.height(6.dp))
                Text(point.label, fontSize = 10.sp, color = Slate)
            }
        }
    }
}
