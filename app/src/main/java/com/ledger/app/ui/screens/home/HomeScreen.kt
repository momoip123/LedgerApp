package com.ledger.app.ui.screens.home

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.animation.core.Animatable
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import com.ledger.app.ui.i18n.I18n
import com.ledger.app.ui.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ledger.app.data.local.TransactionEntity
import com.ledger.app.data.model.Category
import com.ledger.app.data.model.TransactionType
import com.ledger.app.data.model.categoryOf
import com.ledger.app.data.model.formatAmount
import com.ledger.app.data.model.formatDateTime
import com.ledger.app.data.model.formatSigned
import com.ledger.app.data.model.nameOf
import com.ledger.app.data.model.symbolOf
import com.ledger.app.ui.LedgerState
import com.ledger.app.data.model.categoriesFor
import com.ledger.app.ui.components.AddFab
import com.ledger.app.ui.components.CategoryBubble
import com.ledger.app.ui.components.LedgerCard
import com.ledger.app.ui.components.LedgerDatePickerDialog
import com.ledger.app.ui.components.TopContentInset
import com.ledger.app.ui.components.SectionTitle
import com.ledger.app.ui.components.DialogActionPills
import com.ledger.app.ui.components.StackedDangerActions
import com.ledger.app.ui.components.TransactionDetailDialog
import com.ledger.app.ui.theme.LedgerGlass
import com.ledger.app.ui.theme.glassPanel
import com.ledger.app.ui.theme.AppBg
import com.ledger.app.ui.theme.Blue
import com.ledger.app.ui.theme.BannerBg
import com.ledger.app.ui.theme.Coral
import com.ledger.app.ui.theme.LineGray
import com.ledger.app.ui.theme.Mint
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.ledger.app.ui.theme.Navy
import com.ledger.app.ui.theme.Slate
import com.ledger.app.ui.theme.SurfaceWhite
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    state: LedgerState,
    onAdd: () -> Unit,
    onDelete: (Long) -> Unit,
    onSaveEdit: (TransactionEntity, String, String, String, String, TransactionType, Long, String) -> Unit,
    onScrolledChange: (Boolean) -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<TransactionEntity?>(null) }
    var detail by remember { mutableStateOf<TransactionEntity?>(null) }
    var openingId by remember { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<TransactionEntity?>(null) }
    val visible = remember(state.transactions, query) {
        // 首页只展示最近 7 天（含今天），全部账单在「账单」页
        val start = (java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
            add(java.util.Calendar.DAY_OF_YEAR, -6)
        }).timeInMillis
        // 空搜索时只看近 7 天；一旦输入关键词就搜整本账，不能只搜近 7 天让老账目搜不到。
        if (query.isBlank()) {
            state.transactions.filter { it.occurredAt >= start }
        } else {
            state.transactions.filter {
                it.title.contains(query, true) || it.category.contains(query, true) || it.note.contains(query, true)
            }
        }
    }

    val listState = rememberLazyListState()
    val thresholdPx = with(LocalDensity.current) { 24.dp.roundToPx() }
    val scrolled by remember(thresholdPx) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > thresholdPx }
    }
    LaunchedEffect(scrolled) { onScrolledChange(scrolled) }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = TopContentInset, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp)
                    .glassPanel(shape = RoundedCornerShape(50), shadow = 8.dp, strong = true)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = Slate, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 13.sp, color = Navy),
                    cursorBrush = SolidColor(Navy),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text("搜索全部账目 / 分类", fontSize = 13.sp, color = Slate.copy(alpha = 0.8f))
                        }
                        inner()
                    }
                )
            }
        }
        item {
            SectionTitle(if (query.isBlank()) "近 7 天" else "搜索结果", modifier = Modifier.padding(horizontal = 4.dp))
            Text(
                "点卡片查看详情 · 左滑删除",
                fontSize = 11.sp,
                color = Slate.copy(alpha = 0.75f),
                modifier = Modifier.padding(start = 4.dp, top = 3.dp)
            )
        }
        if (visible.isEmpty()) {
            item {
                LedgerCard {
                    Text(
                        if (query.isBlank()) "最近 7 天还没有账目，去「账单」页查看全部记录。" else "没有匹配「$query」的账目。",
                        fontSize = 13.sp,
                        color = Slate
                    )
                }
            }
        } else {
            item {
                LedgerCard(padding = PaddingValues(vertical = 4.dp)) {
                    Column {
                        visible.forEachIndexed { index, item ->
                            SwipeableTransactionRow(
                                item = item,
                                symbol = symbolOf(item.currency, state.customCurrencies),
                                quoteSymbol = symbolOf(item.quoteCurrency, state.customCurrencies),
                                expanded = openingId == item.id,
                                onExpandedChange = { open -> openingId = if (open) item.id else null },
                                onClick = {
                                    if (openingId != null && openingId != item.id) {
                                        openingId = null
                                    } else {
                                        detail = item
                                    }
                                },
                                onRequestDelete = { pendingDelete = item }
                            )
                            if (index != visible.lastIndex) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(start = 60.dp, end = 14.dp)
                                        .height(1.dp)
                                        .background(LineGray.copy(alpha = 0.7f))
                                )
                            }
                        }
                    }
                }
            }
        }
    }

        AddFab(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 120.dp),
            onClick = onAdd
        )
    }

    detail?.let { item ->
        TransactionDetailDialog(
            item = item,
            customCurrencies = state.customCurrencies,
            onClose = { detail = null },
            onEdit = {
                detail = null
                editing = item
            }
        )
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

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = LedgerGlass.dialogSurface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("删除这笔账目？", color = Navy, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "「${item.title.ifBlank { item.note }}」${formatSigned(item.cnyCents, TransactionType.valueOf(item.type))}\n删除后不可恢复。",
                    fontSize = 13.sp,
                    color = Slate,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                StackedDangerActions(
                    cancelText = "取消",
                    confirmText = "删除",
                    onCancel = { pendingDelete = null },
                    onConfirm = {
                        onDelete(item.id)
                        pendingDelete = null
                    }
                )
            },
            dismissButton = {}
        )
    }
}

@Composable
private fun SwipeableTransactionRow(
    item: TransactionEntity,
    symbol: String,
    quoteSymbol: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val offset = remember(item.id) { Animatable(0f) }
    val revealPx = with(LocalDensity.current) { 82.dp.toPx() }
    LaunchedEffect(expanded, revealPx) {
        offset.animateTo(if (expanded) -revealPx else 0f)
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        // 左滑后露出的删除按钮，点了才弹二次确认
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(82.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFFFFECEA))
                .clickable {
                    onRequestDelete()
                    onExpandedChange(false)
                },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.Delete, contentDescription = "删除", tint = Color(0xFFF2543D), modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(3.dp))
                Text("删除", color = Color(0xFFF2543D), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .pointerInput(item.id, revealPx) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            onExpandedChange(offset.value <= -revealPx * 0.45f)
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            offset.snapTo((offset.value + dragAmount).coerceIn(-revealPx, 0f))
                        }
                    }
                }
                .background(Color.White)
                .clickable {
                    if (expanded) onExpandedChange(false) else onClick()
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryBubble(categoryOf(item.category), size = 40.dp)
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                com.ledger.app.ui.i18n.RawText(item.title.ifBlank { item.note }, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Navy)
                Spacer(Modifier.height(2.dp))
                val secondary = when {
                    item.dualCurrency && item.quoteCurrency.isNotBlank() ->
                        "折合 ${formatAmount(item.quoteAmountMinor, true, quoteSymbol)} ${item.quoteCurrency}"
                    item.currency != "CNY" ->
                        "折合 ${formatAmount(item.cnyCents)}"
                    else -> ""
                }
                Text(
                    "${item.category} · ${formatDateTime(item.occurredAt)}" +
                        if (secondary.isNotEmpty()) " · $secondary" else "",
                    fontSize = 11.sp,
                    color = Slate
                )
            }
            Text(
                text = if (item.dualCurrency && item.currency != "CNY")
                    formatSigned(item.amountMinor, TransactionType.valueOf(item.type), symbol)
                else formatSigned(item.cnyCents, TransactionType.valueOf(item.type)),
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (item.type == TransactionType.INCOME.name) Mint else Coral
            )
        }
    }
}

@Composable
internal fun EditTransactionDialog(
    item: TransactionEntity,
    symbol: String,
    currencyName: String,
    quoteSymbol: String = "",
    onDismiss: () -> Unit,
    onSave: (title: String, amountText: String, note: String, category: String, type: TransactionType, occurredAt: Long, quoteAmount: String) -> Unit
) {
    var title by remember(item.id) { mutableStateOf(item.title) }
    var amount by remember(item.id) { mutableStateOf(formatAmount(item.amountMinor, false).replace(",", "")) }
    var note by remember(item.id) { mutableStateOf(item.note) }
    var category by remember(item.id) { mutableStateOf<String?>(null) }
    var subCategory by remember(item.id) { mutableStateOf<String?>(null) }
    var expandedCategory by remember { mutableStateOf<String?>(null) }
    val originalType = TransactionType.valueOf(item.type)
    val originalCategory = item.category.substringBefore(" · ")
    var type by remember(item.id) { mutableStateOf(originalType) }
    var occurredAt by remember(item.id) { mutableStateOf(item.occurredAt) }
    // 第二币种金额允许直接修改，否则汇率变动后只能靠比例缩放，越改越偏
    var quoteAmount by remember(item.id) {
        mutableStateOf(
            if (item.quoteAmountMinor > 0) formatAmount(item.quoteAmountMinor, false).replace(",", "") else ""
        )
    }
    var showEditDatePicker by remember { mutableStateOf(false) }
    val effectiveCategory = when {
        category == null && type == originalType -> item.category
        category == null -> categoriesFor(type).first().key
        subCategory != null -> "$category · $subCategory"
        else -> category!!
    }
    var editTarget by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf(TextFieldValue("")) }

    val valid = amount.replace(",", "").toDoubleOrNull()?.let { it > 0 } == true

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LedgerGlass.dialogSurface,
        shape = RoundedCornerShape(28.dp),
        title = {
            Column {
                Text("编辑账目", color = Navy, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "记账币种：$symbol ${item.currency} · $currencyName" + if (item.dualCurrency) "（多币种）" else "",
                    fontSize = 11.sp,
                    color = Slate
                )
                if (item.dualCurrency && item.quoteCurrency.isNotBlank()) {
                    Text(
                        "第二币种：${formatAmount(item.quoteAmountMinor, true, quoteSymbol)} ${item.quoteCurrency}",
                        fontSize = 11.sp, color = Slate
                    )
                }
                if (item.currency != "CNY") {
                    Text("折合人民币：${formatAmount(item.cnyCents)}", fontSize = 11.sp, color = Slate)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(TransactionType.EXPENSE to "支出", TransactionType.INCOME to "收入").forEach { (value, label) ->
                        val active = type == value
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (!active) AppBg else if (value == TransactionType.EXPENSE) Coral else Mint)
                                .clickable {
                                    type = value
                                    category = null
                                    subCategory = null
                                    expandedCategory = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (active) SurfaceWhite else Slate)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                EditValueRow("日期", editDateLabel(occurredAt)) { showEditDatePicker = true }
                Spacer(Modifier.height(8.dp))
                EditValueRow(I18n.tr("消费渠道"), title.ifBlank { I18n.tr("未填写") }) {
                    draft = TextFieldValue(title, selection = TextRange(title.length))
                    editTarget = "title"
                }
                Spacer(Modifier.height(8.dp))
                EditValueRow("金额", amount.ifBlank { "0.00" }) {
                    draft = TextFieldValue(amount, selection = TextRange(amount.length))
                    editTarget = "amount"
                }
                if (item.dualCurrency && item.quoteCurrency.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    EditValueRow(
                        I18n.tr("第二币种金额"),
                        (quoteAmount.ifBlank { "0.00" }) + " " + item.quoteCurrency
                    ) {
                        draft = TextFieldValue(quoteAmount, selection = TextRange(quoteAmount.length))
                        editTarget = "quote"
                    }
                }
                Spacer(Modifier.height(8.dp))
                EditValueRow(I18n.tr("消费备注"), note.ifBlank { I18n.tr("未填写") }) {
                    draft = TextFieldValue(note, selection = TextRange(note.length))
                    editTarget = "note"
                }
                Spacer(Modifier.height(14.dp))
                Text("分类", fontSize = 12.sp, color = Slate)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    categoriesFor(type).chunked(4).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            rowItems.forEach { c ->
                                EditCategoryTile(
                                    category = c,
                                    active = category == c.key,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    category = c.key
                                    subCategory = null
                                    expandedCategory = if (c.subcategories.isNotEmpty()) c.key else null
                                }
                            }
                            repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            DialogActionPills(
                cancelText = "取消",
                confirmText = "保存",
                onCancel = onDismiss,
                onConfirm = {
                    if (valid) onSave(title, amount, note, effectiveCategory, type, occurredAt, quoteAmount)
                },
                confirmColor = if (type == TransactionType.EXPENSE) Coral else Mint,
                enabled = valid
            )
        },
        dismissButton = {}
    )

    if (showEditDatePicker) {
        LedgerDatePickerDialog(
            initialMillis = occurredAt,
            onDismiss = { showEditDatePicker = false },
            onConfirm = { millis ->
                val selected = Calendar.getInstance().apply { timeInMillis = millis }
                val timeSource = Calendar.getInstance().apply { timeInMillis = occurredAt }
                occurredAt = Calendar.getInstance().apply {
                    set(selected.get(Calendar.YEAR), selected.get(Calendar.MONTH), selected.get(Calendar.DAY_OF_MONTH))
                    set(Calendar.HOUR_OF_DAY, timeSource.get(Calendar.HOUR_OF_DAY))
                    set(Calendar.MINUTE, timeSource.get(Calendar.MINUTE))
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                showEditDatePicker = false
            }
        )
    }

    val expanded = categoriesFor(type).firstOrNull { it.key == expandedCategory }
    if (expanded != null) {
        Dialog(
            onDismissRequest = { expandedCategory = null },
            properties = DialogProperties(dismissOnClickOutside = true)
        ) {
            Column(
                modifier = Modifier
                    .width(310.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(LedgerGlass.surfaceTop)
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        expanded.icon,
                        contentDescription = null,
                        tint = Blue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(expanded.label, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
                        Text("选择二级分类", fontSize = 10.sp, color = Slate)
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(AppBg)
                            .clickable { expandedCategory = null },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "关闭", tint = Slate, modifier = Modifier.size(15.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                expanded.subcategories.chunked(2).forEach { rowSubs ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowSubs.forEach { sub ->
                            val active = subCategory == sub
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (active) Blue else Color.White.copy(alpha = 0.86f))
                                    .clickable {
                                        category = expanded.key
                                        subCategory = sub
                                        expandedCategory = null
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    sub,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    color = if (active) SurfaceWhite else Slate,
                                    maxLines = 1
                                )
                            }
                        }
                        repeat(2 - rowSubs.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }

    if (editTarget != null) {
        val target = editTarget
        val isAmount = target == "amount" || target == "quote"
        val label = when (target) {
            "title" -> I18n.tr("消费渠道")
            "amount" -> I18n.tr("金额")
            "quote" -> I18n.tr("第二币种金额")
            else -> I18n.tr("消费备注")
        }
        val focusRequester = remember { FocusRequester() }
        val keyboard = LocalSoftwareKeyboardController.current
        androidx.compose.runtime.LaunchedEffect(target) {
            delay(180)
            focusRequester.requestFocus()
            draft = draft.copy(selection = TextRange(draft.text.length))
            keyboard?.show()
        }
        AlertDialog(
            onDismissRequest = { editTarget = null },
            containerColor = LedgerGlass.dialogSurface,
            shape = RoundedCornerShape(28.dp),
            title = { Text(label, color = Navy, fontWeight = FontWeight.ExtraBold) },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppBg)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    BasicTextField(
                        value = draft,
                        onValueChange = { input ->
                            val filtered = if (isAmount) input.text.filter { it.isDigit() || it == '.' }.take(10) else input.text.take(120)
                            draft = if (filtered == input.text) input else input.copy(
                                text = filtered,
                                selection = TextRange(
                                    input.selection.start.coerceAtMost(filtered.length),
                                    input.selection.end.coerceAtMost(filtered.length)
                                )
                            )
                        },
                        singleLine = isAmount,
                        maxLines = if (isAmount) 1 else 4,
                        keyboardOptions = KeyboardOptions(keyboardType = if (isAmount) KeyboardType.Decimal else KeyboardType.Text),
                        textStyle = TextStyle(fontSize = 14.sp, color = Navy, lineHeight = 20.sp),
                        cursorBrush = SolidColor(Navy),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = if (isAmount) 0.dp else 44.dp, max = if (isAmount) 80.dp else 120.dp)
                            .focusRequester(focusRequester),
                        decorationBox = { inner ->
                            if (draft.text.isEmpty()) {
                                Text(if (isAmount) "0.00" else "未填写", fontSize = 14.sp, color = Slate.copy(alpha = 0.7f))
                            }
                            inner()
                        }
                    )
                }
            },
            confirmButton = {
                DialogActionPills(
                    cancelText = "取消",
                    confirmText = "确定",
                    onCancel = { editTarget = null },
                    onConfirm = {
                        when (target) {
                            "title" -> title = draft.text.trim()
                            "amount" -> if (draft.text.toDoubleOrNull()?.let { it > 0 } == true) amount = draft.text.trim()
                            "quote" -> if (draft.text.toDoubleOrNull()?.let { it > 0 } == true) quoteAmount = draft.text.trim()
                            else -> note = draft.text.trim()
                        }
                        editTarget = null
                    }
                )
            },
            dismissButton = {}
        )
    }
}

@Composable
private fun EditValueRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.sp, color = Slate, maxLines = 1, modifier = Modifier.width(76.dp))
        Spacer(Modifier.width(8.dp))
        com.ledger.app.ui.i18n.RawText(
            value,
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = Navy,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun EditCategoryTile(
    category: Category,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val blue = Color(0xFF2E9DFF)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) Color(0xFFEAF5FF) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                category.icon,
                contentDescription = category.label,
                tint = if (active) blue else Color(0xFFB5BCC7),
                modifier = Modifier.size(27.dp)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 7.dp, y = 4.dp)
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(if (active) Color.White else Color(0xFFF1F3F6)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (active) blue.copy(alpha = 0.65f) else Color(0xFFB5BCC7),
                    modifier = Modifier.size(9.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            category.label,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) blue else Color(0xFF9AA3B2),
            textAlign = TextAlign.Center,
            lineHeight = 13.sp
        )
    }
}

private fun editDateLabel(millis: Long): String {
    val locale = if (com.ledger.app.ui.i18n.I18n.isChinese) Locale.CHINA else Locale.US
    val pattern = if (com.ledger.app.ui.i18n.I18n.isChinese) "yyyy年M月d日" else "MMM d, yyyy"
    return SimpleDateFormat(pattern, locale).format(Date(millis))
}
