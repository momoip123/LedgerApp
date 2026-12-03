package com.ledger.app.ui.screens.currency

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import com.ledger.app.ui.i18n.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.sp
import com.ledger.app.data.model.CurrencyInfo
import com.ledger.app.data.model.currencyNames
import com.ledger.app.data.model.nameOf
import com.ledger.app.data.model.symbolOf
import com.ledger.app.ui.LedgerState
import com.ledger.app.ui.components.CurrencyGridDialog
import com.ledger.app.ui.components.DialogActionPills
import com.ledger.app.ui.components.LedgerCard
import com.ledger.app.ui.glass.GlassCard
import com.ledger.app.ui.components.StackedDangerActions
import com.ledger.app.ui.theme.LedgerGlass
import com.ledger.app.ui.theme.AppBg
import com.ledger.app.ui.theme.LineGray
import com.ledger.app.ui.theme.Navy
import com.ledger.app.ui.theme.Slate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import com.ledger.app.ui.glass.hazeTopBar
import com.ledger.app.ui.glass.hazeBottomBar
import com.ledger.app.ui.glass.GlassPerformance

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyScreen(
    state: LedgerState,
    onRefresh: () -> Unit,
    onSelectCurrency: (String) -> Unit,
    onScrolledChange: (Boolean) -> Unit = {}
) {
    val customCurrencies = state.customCurrencies
    val base = state.converterCurrency.takeIf { it == "CNY" || it in currencyNames || customCurrencies.any { c -> c.code == it } }
        ?: "CNY"
    var picker by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("1") }
    val amount = amountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 1.0
    val listState = rememberLazyListState()
    val screenHaze = remember { HazeState() }

    // 与新增页口径保持一致：只认实时接口和自定义货币手填汇率，不再用内置静态表凑数。
    val cnyPerUnit: (String) -> Double = { code ->
        if (code == "CNY") 1.0 else {
            state.rates.rates[code]?.takeIf { it > 0.0 }?.let { 1.0 / it }
                ?: customCurrencies.firstOrNull { it.code == code }?.let { it.cnyPerUnit.takeIf { v -> v > 0.0 } }
                ?: 0.0
        }
    }
    val baseCny = cnyPerUnit(base)

    val allCodes = remember(base, customCurrencies, state.rates.rates) {
        // 只列出真正拿得到汇率的币种：没有数据时整页铺 150 行「—」既难看也点不动。
        if (baseCny <= 0.0) return@remember emptyList()
        val builtIn = currencyNames.keys.filter { it != base && cnyPerUnit(it) > 0.0 }.sorted()
        val custom = customCurrencies.map { it.code }
            .filter { it != base && it !in currencyNames && cnyPerUnit(it) > 0.0 }
            .sorted()
        builtIn + custom
    }
    val scrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    LaunchedEffect(scrolled) { onScrolledChange(scrolled) }

    val pullState = rememberPullToRefreshState()
    val density = LocalDensity.current
    var sectionHeightPx by remember { mutableIntStateOf(0) }
    val sectionHeight = with(density) { if (sectionHeightPx > 0) sectionHeightPx.toDp() else 44.dp }

    PullToRefreshBox(
        isRefreshing = state.rates.loading,
        onRefresh = onRefresh,
        state = pullState,
        modifier = Modifier.fillMaxSize(),
        indicator = {}
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.height(88.dp))
        GlassCard(
            modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            blurRadius = 24.dp
        ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { picker = true },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(symbolOf(base, customCurrencies), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF6E5BD6))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    val baseName = nameOf(base, customCurrencies)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            baseName,
                            modifier = Modifier.weight(1f),
                            fontSize = if (baseName.length > 24) 12.sp else if (baseName.length > 16) 14.sp else 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Navy
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(base, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Slate)
                    }
                    Spacer(Modifier.height(3.dp))
                    Text("基准货币 · 点击切换", fontSize = 10.sp, color = Slate)
                }
                Icon(Icons.Filled.KeyboardArrowDown, null, tint = Slate, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF3F8FD))
                    .padding(horizontal = 13.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("金额", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Slate)
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = amountText,
                    onValueChange = { text ->
                        val filtered = text.filter { it.isDigit() || it == '.' }
                        if (filtered.length <= 10) amountText = filtered
                    },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Navy),
                    cursorBrush = SolidColor(Navy),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (amountText.isEmpty()) Text("1", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Slate.copy(alpha = 0.7f))
                        inner()
                    }
                )
                Text(base, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate)
            }
        }
        }

            Spacer(Modifier.height(12.dp))
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().hazeSource(screenHaze),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = sectionHeight + 8.dp, bottom = 150.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (allCodes.isEmpty()) {
                        item(key = "empty-rates") {
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                                blurRadius = 20.dp
                            ) {
                                Text(
                                    "还没有可用的汇率数据。请到「我的 → 汇率 API」添加接口，或添加自定义货币并手填汇率。",
                                    fontSize = 12.sp,
                                    color = Slate,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                    items(allCodes, key = { it }) { code ->
                        val targetCny = cnyPerUnit(code)
                        val rate = if (baseCny > 0.0 && targetCny > 0.0) baseCny / targetCny else 0.0
                        val value = rate * amount
                        RateRow(
                            symbol = symbolOf(code, customCurrencies),
                            code = code,
                            name = nameOf(code, customCurrencies),
                            value = if (value > 0.0) formatRate(value) else "—",
                            base = base,
                            baseToTarget = if (rate > 0.0) formatConversion(rate) else "—",
                            targetToBase = if (rate > 0.0) formatConversion(1.0 / rate) else "—",
                            onClick = { onSelectCurrency(code) }
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(sectionHeight)
                        .zIndex(2f)
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0xFFEAF6FF).copy(alpha = 0.94f),
                                0.82f to Color(0xFFEAF6FF).copy(alpha = 0.86f),
                                1f to Color(0xFFEAF6FF).copy(alpha = 0f)
                            )
                        )
                        .then(
                            if (GlassPerformance.blurEnabled) Modifier.hazeTopBar(screenHaze) else Modifier
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .zIndex(3f)
                        .onSizeChanged { sectionHeightPx = it.height }
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
            Column(Modifier.weight(1f)) {
                Text("全球货币汇率", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
                Spacer(Modifier.height(2.dp))
                Text(
                    if (state.rates.updatedAt > 0) "汇率仅供参考，以当日为准 · ${formatUpdated(state.rates.updatedAt)} 更新"
                    else "汇率仅供参考，以当日为准",
                    fontSize = 9.sp,
                    color = Slate,
                    lineHeight = 13.sp
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.75f))
                    .clickable(onClick = onRefresh)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Refresh, "刷新", tint = Slate, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (state.rates.loading) "刷新中" else "刷新", fontSize = 11.sp, color = Slate)
                }
            }
                }
                if (GlassPerformance.blurEnabled) {
                    Box(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(120.dp).hazeBottomBar(screenHaze)
                    )
                }
            }
        }
    }

    if (picker) {
        CurrencyGridDialog(
            customCurrencies = customCurrencies,
            selected = base,
            onSelect = {
                onSelectCurrency(it)
                picker = false
            },
            onDismiss = { picker = false }
        )
    }

}

private fun formatUpdated(millis: Long): String {
    if (millis <= 0) return com.ledger.app.ui.i18n.I18n.tr("离线缓存")
    val locale = com.ledger.app.ui.i18n.I18n.language.locale
    val pattern = if (com.ledger.app.ui.i18n.I18n.isChinese) "M月d日 HH:mm" else "MMM d HH:mm"
    return SimpleDateFormat(pattern, locale).format(Date(millis))
}

private fun formatRate(value: Double): String {
    val text = when {
        value >= 1000.0 -> String.format(Locale.CHINA, "%,.2f", value)
        value >= 1.0 -> String.format(Locale.CHINA, "%.4f", value)
        else -> String.format(Locale.CHINA, "%.6f", value)
    }
    return text.trimEnd('0').trimEnd('.')
}


@Composable
private fun RateRow(
    symbol: String,
    code: String,
    name: String,
    value: String,
    base: String,
    baseToTarget: String,
    targetToBase: String,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp),
        blurRadius = 20.dp
    ) {
    Column(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(38.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    symbol.take(3),
                    fontSize = if (symbol.length > 2) 10.sp else 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF6E5BD6),
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        modifier = Modifier.weight(1f),
                        fontSize = if (name.length > 28) 10.sp else if (name.length > 20) 11.sp else if (name.length > 14) 12.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Navy,
                        lineHeight = 15.sp
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(value, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111111))
                Spacer(Modifier.height(2.dp))
                Text(code, fontSize = 9.sp, color = Slate, maxLines = 1)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "1 $base = $baseToTarget $code  ·  1 $code = $targetToBase $base",
            fontSize = 9.sp,
            color = Slate,
            modifier = Modifier.fillMaxWidth()
        )
    }
    }
}

private fun formatConversion(value: Double): String {
    val text = when {
        value >= 100.0 -> String.format(Locale.CHINA, "%.2f", value)
        value >= 1.0 -> String.format(Locale.CHINA, "%.4f", value)
        else -> String.format(Locale.CHINA, "%.6f", value)
    }
    return text.trimEnd('0').trimEnd('.')
}
