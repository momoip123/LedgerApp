package com.ledger.app.ui.screens.bills

import androidx.compose.foundation.background
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ledger.app.data.local.TransactionEntity
import com.ledger.app.data.model.TransactionType
import com.ledger.app.data.model.categoryOf
import com.ledger.app.data.model.formatAmount
import com.ledger.app.data.model.formatSigned
import com.ledger.app.data.model.monthRange
import com.ledger.app.data.model.nameOf
import com.ledger.app.data.model.symbolOf
import com.ledger.app.ui.LedgerState
import com.ledger.app.ui.components.CategoryBubble
import com.ledger.app.ui.components.LedgerCard
import com.ledger.app.ui.components.TopContentInset
import com.ledger.app.ui.components.DialogActionPills
import com.ledger.app.ui.components.StackedDangerActions
import com.ledger.app.ui.i18n.Text
import com.ledger.app.ui.screens.stats.StatsScreen
import com.ledger.app.ui.screens.home.EditTransactionDialog
import com.ledger.app.ui.components.TransactionDetailDialog
import com.ledger.app.ui.theme.LedgerGlass
import com.ledger.app.ui.theme.glassPanel
import com.ledger.app.ui.theme.AppBg
import com.ledger.app.ui.theme.Coral
import com.ledger.app.ui.theme.LineGray
import com.ledger.app.ui.theme.Mint
import com.ledger.app.ui.theme.Navy
import com.ledger.app.ui.theme.Slate
import com.ledger.app.ui.theme.SurfaceWhite
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun BillsStatsScreen(
    state: LedgerState,
    onSaveEdit: (TransactionEntity, String, String, String, String, TransactionType, Long, String) -> Unit,
    onDelete: (Long) -> Unit,
    onScrolledChange: (Boolean) -> Unit = {},
    initialTab: Int = 0,
    showTabSwitch: Boolean = true,
    onBack: () -> Unit = {}
) {
    var detail by remember { mutableStateOf<TransactionEntity?>(null) }
    var editing by remember { mutableStateOf<TransactionEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<TransactionEntity?>(null) }
    var openedBillId by remember { mutableStateOf<Long?>(null) }
    var tab by remember { mutableStateOf(initialTab) }
    Column(Modifier.fillMaxSize()) {
        if (showTabSwitch) Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp)
                .glassPanel(shape = RoundedCornerShape(50), shadow = 10.dp, strong = true)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("账单", "统计").forEachIndexed { index, label ->
                val active = tab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (active) Navy else SurfaceWhite)
                        .clickable { tab = index }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) SurfaceWhite else Slate
                    )
                }
            }
        }
        if (tab == 0) {
            BillsList(
                state = state,
                modifier = Modifier.weight(1f),
                onOpen = { detail = it },
                onRequestDelete = { pendingDelete = it },
                openedId = openedBillId,
                onOpenedChange = { openedBillId = it },
                onScrolledChange = onScrolledChange
            )
        } else {
            Box(Modifier.weight(1f)) { StatsScreen(state, onScrolledChange = onScrolledChange, onBack = onBack) }
        }
    }

    detail?.let { item ->
        TransactionDetailDialog(
            item = item,
            customCurrencies = state.customCurrencies,
            onClose = { detail = null },
            onEdit = { detail = null; editing = item }
        )
    }
    pendingDelete?.let { item ->
        Dialog(
            onDismissRequest = { pendingDelete = null; openedBillId = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 360.dp),
                shape = RoundedCornerShape(26.dp),
                color = LedgerGlass.dialogSurface,
                tonalElevation = 1.dp,
                shadowElevation = 12.dp
            ) {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 22.dp)) {
                    Text(
                        "删除这笔账目？",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Navy
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "删除后不可恢复。",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF343A43),
                        lineHeight = 23.sp
                    )
                    Spacer(Modifier.height(22.dp))
                    StackedDangerActions(
                        cancelText = "取消",
                        confirmText = "删除",
                        onCancel = {
                            pendingDelete = null
                            openedBillId = null
                        },
                        onConfirm = {
                            onDelete(item.id)
                            pendingDelete = null
                            openedBillId = null
                        }
                    )
                }
            }
        }
    }
    editing?.let { item ->
        EditTransactionDialog(
            item = item,
            symbol = symbolOf(item.currency, state.customCurrencies),
            currencyName = nameOf(item.currency, state.customCurrencies),
            quoteSymbol = symbolOf(item.quoteCurrency, state.customCurrencies),
            onDismiss = { editing = null },
            onSave = { title, amountText, note, category, type, dateMillis, quoteAmount ->
                onSaveEdit(item, title, amountText, note, category, type, dateMillis, quoteAmount)
                editing = null
            }
        )
    }
}

@Composable
private fun BillsList(
    state: LedgerState,
    modifier: Modifier = Modifier,
    onOpen: (TransactionEntity) -> Unit,
    onRequestDelete: (TransactionEntity) -> Unit,
    openedId: Long?,
    onOpenedChange: (Long?) -> Unit,
    onScrolledChange: (Boolean) -> Unit = {}
) {
    val listState = rememberLazyListState()
    val thresholdPx = with(LocalDensity.current) { 24.dp.roundToPx() }
    val scrolled by remember(thresholdPx) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > thresholdPx }
    }
    LaunchedEffect(scrolled) { onScrolledChange(scrolled) }
    val grouped = remember(state.transactions) {
        state.transactions
            .groupBy { startOfDay(it.occurredAt) }
            .toList()
            .sortedByDescending { it.first }
            .map { (day, items) -> day to items.sortedByDescending { it.occurredAt } }
    }
    val monthSum = remember(state.transactions) {
        val range = monthRange()
        state.transactions.filter {
            it.type == TransactionType.EXPENSE.name && it.occurredAt >= range.first && it.occurredAt < range.second
        }.sumOf { it.cnyCents }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 88.dp, bottom = 156.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("全部账单", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
                    Spacer(Modifier.height(2.dp))
                    Text("共 ${state.transactions.size} 笔 · 按日期分组", fontSize = 10.sp, color = Slate)
                }
                Text("本月 ${formatAmount(monthSum)}", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Coral)
            }
            Spacer(Modifier.height(2.dp))
        }
        if (grouped.isEmpty()) {
            item {
                Spacer(Modifier.height(10.dp))
                LedgerCard {
                    Text("还没有账目，去首页记一笔。", fontSize = 13.sp, color = Slate)
                }
            }
        } else {
            // 每一笔账单都是独立的 LazyColumn item。这样即使某一天导入了几千笔，
            // 也只会组合当前屏幕可见的行，不会把整天的数据一次性塞进 UI。
            grouped.forEachIndexed { groupIndex, (day, dayItems) ->
                if (groupIndex > 0) {
                    item(key = "gap-$day") { Spacer(Modifier.height(10.dp)) }
                }
                item(key = "date-$day", contentType = "date") {
                    BillGroupTop(day = day, items = dayItems)
                }
                items(dayItems, key = { "bill-${it.id}" }, contentType = { "bill" }) { item ->
                    val isLast = item === dayItems.last() || item.id == dayItems.last().id
                    BillGroupRow(
                        item = item,
                        state = state,
                        isLast = isLast,
                        expanded = openedId == item.id,
                        onExpandedChange = { open -> onOpenedChange(if (open) item.id else null) },
                        onClick = { onOpen(item) },
                        onRequestDelete = { onRequestDelete(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BillGroupTop(day: Long, items: List<TransactionEntity>) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
            .background(Color.White.copy(alpha = 0.64f))
    ) {
        DateHeading(day = day, items = items)
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(LineGray.copy(alpha = 0.55f))
        )
    }
}

@Composable
private fun BillGroupRow(
    item: TransactionEntity,
    state: LedgerState,
    isLast: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val shape = if (isLast) RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)
        else RoundedCornerShape(0.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.64f))
    ) {
        SwipeableBillRow(
            item = item,
            state = state,
            expanded = expanded,
            onExpandedChange = onExpandedChange,
            onClick = onClick,
            onRequestDelete = onRequestDelete
        )
        if (!isLast) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 58.dp, end = 12.dp)
                    .height(1.dp)
                    .background(LineGray.copy(alpha = 0.7f))
            )
        }
    }
}

@Composable
private fun DateHeading(day: Long, items: List<TransactionEntity>) {
    val expense = items.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.cnyCents }
    val income = items.filter { it.type == TransactionType.INCOME.name }.sumOf { it.cnyCents }
    val cal = Calendar.getInstance().apply { timeInMillis = day }
    val now = Calendar.getInstance()
    val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    val sameYear = cal.get(Calendar.YEAR) == now.get(Calendar.YEAR)
    val locale = com.ledger.app.ui.i18n.I18n.language.locale
    val datePattern = if (com.ledger.app.ui.i18n.I18n.isChinese) {
        if (sameYear) "M月d日" else "yyyy年M月d日"
    } else {
        if (sameYear) "MMM d" else "MMM d, yyyy"
    }
    val dateText = SimpleDateFormat(datePattern, locale).format(Date(day))
    val relative = when {
        isSameDay(cal, now) -> "今天"
        isSameDay(cal, yesterday) -> "昨天"
        else -> ""
    }
    val weekday = SimpleDateFormat("EEE", locale).format(Date(day))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.34f))
            .padding(start = 10.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 左侧蓝色竖条把日期这一栏从账单卡片中“提”出来
        Box(
            Modifier
                .width(3.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF1A6BFF))
        )
        Spacer(Modifier.width(7.dp))
        Text(
            listOf(relative, dateText).filter { it.isNotBlank() }.joinToString(" · "),
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Navy,
            maxLines = 1
        )
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.74f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(weekday, fontSize = 8.sp, color = Navy.copy(alpha = 0.72f), fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.weight(1f))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            InlineDateStat(label = "支出", amount = formatAmount(expense), amountColor = Coral)
            Text("·", fontSize = 8.sp, color = Slate.copy(alpha = 0.6f))
            InlineDateStat(label = "收入", amount = formatAmount(income), amountColor = Color(0xFF0FAF7A))
            Text("·", fontSize = 8.sp, color = Slate.copy(alpha = 0.6f))
            Text(
                com.ledger.app.ui.i18n.I18n.tr("共 {n} 笔").replace("{n}", items.size.toString()),
                fontSize = 8.sp,
                color = Slate,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun InlineDateStat(label: String, amount: String, amountColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 8.sp, color = Slate, maxLines = 1)
        Spacer(Modifier.width(2.dp))
        Text(amount, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = amountColor, maxLines = 1)
    }
}

@Composable
private fun SwipeableBillRow(
    item: TransactionEntity,
    state: LedgerState,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val offset = remember(item.id) { Animatable(0f) }
    var dragOffset by remember(item.id) { mutableStateOf(0f) }
    var dragging by remember(item.id) { mutableStateOf(false) }
    val revealPx = with(LocalDensity.current) { 76.dp.toPx() }
    LaunchedEffect(expanded, revealPx) {
        if (expanded) {
            offset.animateTo(-revealPx)
            dragOffset = -revealPx
        } else {
            // 关闭时立即归位，避免上一条还停在滑开状态
            offset.snapTo(0f)
            dragOffset = 0f
        }
    }
    Box(Modifier.fillMaxWidth().clipToBounds().testTag("bill-row-${item.id}")) {
        BillRow(
            item = item,
            state = state,
            modifier = Modifier
                .drawWithContent {
                    clipRect(0f, 0f, size.width, size.height) {
                        translate(left = offset.value) {
                            this@drawWithContent.drawContent()
                        }
                    }
                }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        dragOffset = (dragOffset + delta).coerceIn(-revealPx, 0f)
                        scope.launch { offset.snapTo(dragOffset) }
                    },
                    onDragStarted = {
                        dragging = true
                        // 开始滑另一条时，先收起上一条已展开的账单
                        if (!expanded) onExpandedChange(false)
                    },
                    onDragStopped = {
                        dragging = false
                        val open = dragOffset <= -revealPx * 0.45f
                        onExpandedChange(open)
                        if (!open) {
                            scope.launch {
                                offset.animateTo(0f)
                                dragOffset = 0f
                            }
                        }
                    }
                ),
            onOpen = {
                if (expanded) onExpandedChange(false) else onClick()
            }
        )
        if (expanded || (dragging && dragOffset < -4f)) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(vertical = 7.dp, horizontal = 4.dp)
                    .width(68.dp)
                    .height(38.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFFECEA))
                    .clickable { onRequestDelete() },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Delete, contentDescription = "删除", tint = Color(0xFFF2543D), modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("删除", color = Color(0xFFF2543D), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun BillRow(
    item: TransactionEntity,
    state: LedgerState,
    modifier: Modifier = Modifier,
    onOpen: (TransactionEntity) -> Unit
) {
    val symbol = symbolOf(item.currency, state.customCurrencies)
    val quoteSymbol = symbolOf(item.quoteCurrency, state.customCurrencies)
    val time = if (com.ledger.app.data.model.hasTimeOfDay(item.occurredAt))
        SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(Date(item.occurredAt)) else ""
    val secondary = when {
        item.dualCurrency && item.quoteCurrency.isNotBlank() ->
            "折合 ${formatAmount(item.quoteAmountMinor, true, quoteSymbol)} ${item.quoteCurrency}"
        item.currency != "CNY" -> "折合 ${formatAmount(item.cnyCents)}"
        else -> ""
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpen(item) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryBubble(categoryOf(item.category), size = 36.dp, iconSize = 17.dp)
        Spacer(Modifier.size(10.dp))
        Column(Modifier.weight(1f)) {
            com.ledger.app.ui.i18n.RawText(
                item.title.ifBlank { item.note },
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Navy,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                item.category + (if (time.isNotEmpty()) " · $time" else "") +
                    (if (item.currency != "CNY") " · ${nameOf(item.currency, state.customCurrencies)}" else "") +
                    (if (secondary.isNotEmpty()) " · $secondary" else ""),
                fontSize = 10.sp,
                color = Slate
            )
        }
        Text(
            text = formatSigned(item.amountMinor, TransactionType.valueOf(item.type), symbol),
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (item.type == TransactionType.INCOME.name) Mint else Coral
        )
    }
}

private fun startOfDay(epoch: Long): Long = (Calendar.getInstance().apply {
    timeInMillis = epoch
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}).timeInMillis

private fun isSameDay(a: Calendar, b: Calendar): Boolean =
    a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
