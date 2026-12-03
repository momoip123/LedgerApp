package com.ledger.app.ui.screens.add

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import com.ledger.app.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.delay
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ledger.app.data.model.Category
import com.ledger.app.data.model.CurrencyInfo
import com.ledger.app.data.model.TransactionType
import com.ledger.app.data.model.categoriesFor
import com.ledger.app.data.model.nameOf
import com.ledger.app.data.model.symbolOf
import com.ledger.app.data.model.formatAmount
import com.ledger.app.ui.components.CategoryBubble
import com.ledger.app.ui.components.LedgerDatePickerDialog
import com.ledger.app.ui.components.CurrencyGridDialog
import com.ledger.app.ui.components.DialogActionPills
import com.ledger.app.ui.components.LedgerCard
import com.ledger.app.ui.components.CheckToggle
import com.ledger.app.ui.theme.LedgerGlass
import com.ledger.app.ui.theme.AppBg
import com.ledger.app.ui.theme.BannerBg
import com.ledger.app.ui.theme.Blue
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

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AddScreen(
    customCurrencies: List<CurrencyInfo>,
    initialCategory: String?,
    onEditConsumed: () -> Unit,
    onBack: () -> Unit,
    cnyPerUnit: (String) -> Double,
    onSave: (type: TransactionType, category: String, amount: String, currency: String, title: String, note: String, occurredAt: Long, dualCurrency: Boolean, quoteCurrency: String, quoteAmount: String, manualCnyPerUnit: Double) -> Unit,
    initialCurrency: String = "CNY"
) {
    val context = LocalContext.current
    var type by rememberSaveable { mutableStateOf(TransactionType.EXPENSE) }
    var amount by rememberSaveable { mutableStateOf("") }
    var currency by rememberSaveable { mutableStateOf(initialCurrency) }
    var targetCurrency by rememberSaveable { mutableStateOf(if (initialCurrency == "CNY") "CNY" else "CNY") }
    var currencyDialogForTarget by remember { mutableStateOf(false) }
    var category by rememberSaveable { mutableStateOf(initialCategory ?: "餐饮") }
    var subCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var expandedCategory by remember { mutableStateOf<String?>(null) }
    var title by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var occurredAt by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
    var currencyDialog by remember { mutableStateOf(false) }
    var dualCurrency by rememberSaveable { mutableStateOf(false) }
    var foreignAmount by rememberSaveable { mutableStateOf("") }
    var foreignEdited by rememberSaveable { mutableStateOf(false) }
    var manualRateText by rememberSaveable { mutableStateOf("") }
    // 没配汇率接口时，允许手动填写「1 记账币种 = ? CNY」，手动填写优先于接口汇率
    var manualSourceRateText by rememberSaveable { mutableStateOf("") }
    var showRateEditor by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    fun updateDualCurrency(next: Boolean) {
        dualCurrency = next
        manualRateText = ""
        foreignAmount = ""
        foreignEdited = false
        if (next && targetCurrency == currency) {
            targetCurrency = if (currency == "CNY") "USD" else "CNY"
        }
    }
    var customCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var customOpen by remember { mutableStateOf(false) }
    var customDraft by remember { mutableStateOf("") }
    var inputTarget by remember { mutableStateOf<String?>(null) }
    var inputDraft by remember { mutableStateOf("") }

    // 双币种/外币折算只认「我的 → 汇率 API」返回的实时汇率，不使用内置汇率
    val apiSourceCnyPerUnit = cnyPerUnit(currency)
    val targetCnyPerUnit = cnyPerUnit(targetCurrency)
    val manualSourceCnyPerUnit = manualSourceRateText.toDoubleOrNull()?.takeIf { it > 0.0 }
    // 手动填写的汇率优先，接口汇率次之
    val sourceCnyPerUnit = manualSourceCnyPerUnit ?: apiSourceCnyPerUnit
    val sourceRateReady = currency == "CNY" || sourceCnyPerUnit > 0.0
    val targetRateReady = targetCurrency == "CNY" || targetCnyPerUnit > 0.0
    val needsManualSourceRate = currency != "CNY" && apiSourceCnyPerUnit <= 0.0

    // 换币种后旧的手填汇率不再适用，必须清空，否则会把 USD 的汇率用到 EUR 上
    androidx.compose.runtime.LaunchedEffect(currency, targetCurrency) {
        manualSourceRateText = ""
        manualRateText = ""
    }

    // 有汇率接口时，按当日汇率自动填入外币金额；用户手动改过后不再覆盖
    androidx.compose.runtime.LaunchedEffect(amount, currency, targetCurrency, dualCurrency, manualRateText, manualSourceRateText) {
        if (!dualCurrency) return@LaunchedEffect
        val input = amount.replace(",", "").toDoubleOrNull()?.takeIf { it > 0.0 }
        if (input == null) {
            // 上方金额被清空时，自动换算的下方金额也一起清空
            foreignAmount = ""
            foreignEdited = false
            return@LaunchedEffect
        }
        if (foreignEdited) return@LaunchedEffect
        val source = sourceCnyPerUnit
        val target = targetCnyPerUnit
        val manualRate = manualRateText.toDoubleOrNull()?.takeIf { it > 0.0 }
        val effectiveRate = manualRate ?: (source / target).takeIf { source > 0.0 && target > 0.0 }
        if (effectiveRate != null && effectiveRate > 0.0) {
            foreignAmount = String.format(Locale.US, "%.2f", input * effectiveRate)
        }
    }

    if (initialCategory != null) {
        androidx.compose.runtime.LaunchedEffect(initialCategory) {
            if (initialCategory == "收入") {
                type = TransactionType.INCOME
                category = "其他收入"
                subCategory = null
            } else {
                category = initialCategory.substringBefore(" · ")
                subCategory = initialCategory.substringAfter(" · ", "").ifBlank { null }
            }
            onEditConsumed()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // 固定顶栏：返回 / 标题 / 对勾保存
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(50))
                    .background(LedgerGlass.surfaceTop)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = Navy,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            Text("记一笔", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
            Spacer(Modifier.weight(1f))
            val primaryAmount = amount.toDoubleOrNull()?.takeIf { it > 0.0 }
            val foreignValue = foreignAmount.toDoubleOrNull()?.takeIf { it > 0.0 }
            val manualRateValue = manualRateText.toDoubleOrNull()?.takeIf { it > 0.0 }
            val canSave = if (dualCurrency) {
                val autoQuoteReady = targetRateReady && (manualRateValue != null || sourceRateReady)
                sourceRateReady && primaryAmount != null && (foreignValue != null || autoQuoteReady)
            } else {
                primaryAmount != null && sourceRateReady
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (canSave) Navy else Navy.copy(alpha = 0.12f))
                    .clickable(enabled = canSave) {
                        val input = amount.toDoubleOrNull() ?: 0.0
                        val sourceRate = sourceCnyPerUnit
                        val targetRate = targetCnyPerUnit
                        val manualForeign = foreignAmount.toDoubleOrNull()?.takeIf { it > 0.0 }
                        val manualRate = manualRateText.toDoubleOrNull()?.takeIf { it > 0.0 }
                        val effectiveRate = manualRate
                            ?: (sourceRate / targetRate).takeIf { it > 0.0 && targetRate > 0.0 }
                        if (sourceRate <= 0.0) return@clickable
                        val quoteAmount = if (dualCurrency) {
                            val computed = manualForeign?.let { String.format(Locale.US, "%.2f", it) }
                                ?: effectiveRate?.let { String.format(Locale.US, "%.2f", input * it) }
                            computed ?: return@clickable
                        } else ""
                        val savedCategory = if (subCategory != null) "$category · $subCategory" else category
                        onSave(
                            type, savedCategory, amount, currency, title, note, occurredAt, dualCurrency,
                            if (dualCurrency) targetCurrency else "", quoteAmount,
                            if (manualSourceCnyPerUnit != null) manualSourceCnyPerUnit else 0.0
                        )
                        amount = ""
                        title = ""
                        note = ""
                        // 外币开关和金额一起复位，避免下一笔沿用上一笔的币种与手填汇率
                        dualCurrency = false
                        foreignAmount = ""
                        foreignEdited = false
                        manualRateText = ""
                        manualSourceRateText = ""
                        occurredAt = System.currentTimeMillis()
                        customCategory = null
                        subCategory = null
                        expandedCategory = null
                        category = categoriesFor(type).first().key
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = "保存",
                    tint = if (canSave) SurfaceWhite else Slate.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        LedgerCard {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(AppBg)
                        .padding(4.dp)
                ) {
                    TransactionType.entries.forEach { item ->
                        val active = item == type
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(if (active) Blue else Color.White.copy(alpha = 0.82f))
                                .clickable {
                                    type = item
                                    category = categoriesFor(item).first().key
                                    subCategory = null
                                    expandedCategory = null
                                    customCategory = null
                                }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                item.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) SurfaceWhite else Slate
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showDatePicker = true }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = "选择日期", tint = Slate, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(
                            formatAddDate(occurredAt),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Navy
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { currencyDialogForTarget = false; currencyDialog = true }
                            .testTag("add-currency-picker")
                            .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${symbolOf(currency, customCurrencies)} $currency · ${nameOf(currency, customCurrencies)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Navy
                            )
                            Spacer(Modifier.size(4.dp))
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "选择货币", tint = Navy, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(symbolOf(currency, customCurrencies), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
                    Spacer(Modifier.size(6.dp))
                    BasicTextField(
                        value = amount,
                        onValueChange = { input ->
                            amount = input.filter { it.isDigit() || it == '.' }.take(10)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = Navy),
                        cursorBrush = SolidColor(Navy),
                        modifier = Modifier.weight(1f).testTag("add-primary-amount"),
                        decorationBox = { inner ->
                            if (amount.isEmpty()) {
                                Text("0.00", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = Slate.copy(alpha = 0.45f))
                            }
                            inner()
                        }
                    )
                }
                if (needsManualSourceRate) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFFF4E5))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("1 $currency =", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8A5A12))
                        Spacer(Modifier.size(6.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.9f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            BasicTextField(
                                value = manualSourceRateText,
                                onValueChange = { input -> manualSourceRateText = input.filter { it.isDigit() || it == '.' }.take(10) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Navy),
                                cursorBrush = SolidColor(Navy),
                                modifier = Modifier.fillMaxWidth().testTag("add-manual-rate"),
                                decorationBox = { inner ->
                                    if (manualSourceRateText.isBlank()) {
                                        Text("手动填写汇率", fontSize = 12.sp, color = Slate.copy(alpha = 0.6f))
                                    }
                                    inner()
                                }
                            )
                        }
                        Spacer(Modifier.size(6.dp))
                        Text("CNY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8A5A12))
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(LineGray))
                Spacer(Modifier.height(10.dp))

                // 双币种开关：默认单币种
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppBg)
                        .clickable { updateDualCurrency(!dualCurrency) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "外币记账",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Navy
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        if (dualCurrency) "可直接填写 $targetCurrency 实际金额"
                        else "默认单币种 · 点击启用手动外币",
                        fontSize = 10.sp,
                        color = Slate,
                        modifier = Modifier.weight(1f)
                    )
                    CheckToggle(checked = dualCurrency, onCheckedChange = { updateDualCurrency(it) })
                }

                androidx.compose.animation.AnimatedVisibility(visible = dualCurrency) {
                    val sourceRate = sourceCnyPerUnit
                    val targetRate = targetCnyPerUnit
                    val autoRate = if (sourceRate > 0.0 && targetRate > 0.0) sourceRate / targetRate else 0.0
                    val manualRate = manualRateText.toDoubleOrNull()?.takeIf { it > 0.0 }
                    val effectiveRate = manualRate ?: autoRate
                    val hasRate = effectiveRate > 0.0
                    val original = amount.replace(",", "").toDoubleOrNull() ?: 0.0
                    val converted = if (hasRate) original * effectiveRate else 0.0
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.82f))
                            .border(1.dp, Color.White.copy(alpha = 0.95f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { currencyDialogForTarget = true; currencyDialog = true }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("外币币种", fontSize = 11.sp, color = Slate)
                            Spacer(Modifier.weight(1f))
                            Text(
                                "${symbolOf(targetCurrency, customCurrencies)} $targetCurrency · ${nameOf(targetCurrency, customCurrencies)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Navy
                            )
                            Spacer(Modifier.size(4.dp))
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "选择货币", tint = Navy, modifier = Modifier.size(16.dp))
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .height(1.dp)
                                .background(Navy.copy(alpha = 0.08f))
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(symbolOf(targetCurrency, customCurrencies), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
                            Spacer(Modifier.size(6.dp))
                            BasicTextField(
                                value = foreignAmount,
                                onValueChange = { input -> foreignEdited = true; foreignAmount = input.filter { it.isDigit() || it == '.' }.take(12) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                textStyle = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Navy),
                                cursorBrush = SolidColor(Navy),
                                modifier = Modifier.weight(1f).testTag("add-foreign-amount"),
                                decorationBox = { inner ->
                                    if (foreignAmount.isEmpty()) {
                                        Text("0.00", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Slate.copy(alpha = 0.45f))
                                    }
                                    inner()
                                }
                            )
                            Text(nameOf(targetCurrency, customCurrencies), fontSize = 11.sp, color = Slate)
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .height(1.dp)
                                .background(Navy.copy(alpha = 0.08f))
                        )
                        // 汇率行：有接口汇率就显示自动值，没有就让用户点开手动填
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showRateEditor = true }
                                .testTag("add-rate-row")
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("换算汇率", fontSize = 11.sp, color = Slate)
                            Spacer(Modifier.weight(1f))
                            Text(
                                when {
                                    manualRate != null -> "1 $currency = ${"%.4f".format(manualRate)} $targetCurrency"
                                    autoRate > 0.0 -> "1 $currency = ${"%.4f".format(autoRate)} $targetCurrency"
                                    else -> "手动填写汇率"
                                },
                                fontSize = 11.sp,
                                fontWeight = if (manualRate != null || autoRate > 0.0) FontWeight.Bold else FontWeight.Normal,
                                color = if (manualRate != null || autoRate > 0.0) Navy else Color(0xFF8A5A12)
                            )
                            Spacer(Modifier.size(4.dp))
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = "填写汇率",
                                tint = if (manualRate != null || autoRate > 0.0) Slate else Color(0xFF8A5A12),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    if (showRateEditor) {
                        var draft by remember { mutableStateOf(manualRateText.ifBlank { if (autoRate > 0.0) "%.4f".format(autoRate) else "" }) }
                        AlertDialog(
                            onDismissRequest = { showRateEditor = false },
                            containerColor = com.ledger.app.ui.theme.AppBg,
                            shape = RoundedCornerShape(20.dp),
                            title = { Text(com.ledger.app.ui.i18n.I18n.tr("汇率"), fontWeight = FontWeight.ExtraBold, color = Navy, fontSize = 17.sp) },
                            text = {
                                Column {
                                    Text("1 $currency =", fontSize = 12.sp, color = Slate)
                                    Spacer(Modifier.height(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White)
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                    ) {
                                        BasicTextField(
                                            value = draft,
                                            onValueChange = { draft = it.filter { c -> c.isDigit() || c == '.' }.take(10) },
                                            singleLine = true,
                                            textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Navy),
                                            cursorBrush = SolidColor(Navy),
                                            modifier = Modifier.fillMaxWidth(),
                                            decorationBox = { inner ->
                                                if (draft.isBlank()) Text("0.0000", fontSize = 14.sp, color = Slate.copy(alpha = 0.6f))
                                                inner()
                                            }
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text("目标币种：$targetCurrency", fontSize = 10.sp, color = Slate)
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    val value = draft.toDoubleOrNull()?.takeIf { it > 0.0 }
                                    manualRateText = value?.let { "%.4f".format(it) } ?: ""
                                    showRateEditor = false
                                }) { Text(com.ledger.app.ui.i18n.I18n.tr("确定"), color = Blue, fontWeight = FontWeight.Bold) }
                            },
                            dismissButton = {
                                Row {
                                    if (manualRate != null) {
                                        TextButton(onClick = { manualRateText = ""; showRateEditor = false }) {
                                            Text(com.ledger.app.ui.i18n.I18n.tr("恢复自动"), color = Slate)
                                        }
                                    }
                                    TextButton(onClick = { showRateEditor = false }) {
                                        Text(com.ledger.app.ui.i18n.I18n.tr("取消"), color = Slate)
                                    }
                                }
                            }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))

            }
        }

        Spacer(Modifier.height(12.dp))

        if (dualCurrency && (!sourceRateReady || !targetRateReady)) {
            com.ledger.app.ui.components.MintBanner(
                if (!sourceRateReady)
                    "还没有 $currency 的汇率，请在上方手动填写「1 $currency = ? CNY」，填好后即可保存。"
                else
                    "缺少 $targetCurrency 汇率，可在外币区域手动填写换算比率后再保存。"
            )
            Spacer(Modifier.height(12.dp))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

        LedgerCard {
            Column {
                Text("选择分类", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
                Spacer(Modifier.height(8.dp))
                val slots: List<Category?> = categoriesFor(type) + null
                slots.chunked(5).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.Top
                    ) {
                        rowItems.forEachIndexed { index, item ->
                            if (index > 0) Spacer(Modifier.width(4.dp))
                            if (item == null) {
                                CustomCategoryChip(
                                    label = customCategory ?: "自定义",
                                    selected = customCategory != null && category == customCategory,
                                    modifier = Modifier.width(54.dp)
                                ) {
                                    customDraft = customCategory ?: ""
                                    subCategory = null
                                    expandedCategory = null
                                    customOpen = true
                                }
                            } else {
                                CategoryChip(
                                    category = item,
                                    selected = category == item.key,
                                    showArrow = item.subcategories.isNotEmpty(),
                                    expanded = expandedCategory == item.key,
                                    modifier = Modifier.width(54.dp)
                                ) {
                                    category = item.key
                                    subCategory = null
                                    expandedCategory = if (item.subcategories.isNotEmpty()) {
                                        if (expandedCategory == item.key) null else item.key
                                    } else null
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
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
            }
        }

        LedgerCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FormRow(label = "消费渠道") {
                    FormPicker(value = title, placeholder = "商家 / 平台，可不填") {
                        inputDraft = title
                        inputTarget = "channel"
                    }
                }
                FormRow(label = "消费备注") {
                    FormPicker(value = note, placeholder = "补充说明，可不填") {
                        inputDraft = note
                        inputTarget = "note"
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        }
    }

    if (inputTarget != null) {
        val focusRequester = remember { FocusRequester() }
        val keyboard = LocalSoftwareKeyboardController.current
        LaunchedEffect(inputTarget) {
            delay(180)
            focusRequester.requestFocus()
            keyboard?.show()
        }
        AlertDialog(
            onDismissRequest = { inputTarget = null },
            containerColor = LedgerGlass.dialogSurface,
            shape = RoundedCornerShape(28.dp),
            title = {
                Column {
                    Text(
                        if (inputTarget == "channel") "消费渠道" else "消费备注",
                        color = Navy,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text("输入后点确定，内容会写回这笔账目", fontSize = 11.sp, color = Slate)
                }
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppBg)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    BasicTextField(
                        value = inputDraft,
                        onValueChange = { inputDraft = it.take(120) },
                        singleLine = false,
                        maxLines = 4,
                        textStyle = TextStyle(fontSize = 14.sp, color = Navy, lineHeight = 20.sp),
                        cursorBrush = SolidColor(Navy),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp, max = 120.dp)
                            .focusRequester(focusRequester),
                        decorationBox = { inner -> inner() }
                    )
                }
            },
            confirmButton = {
                DialogActionPills(
                    cancelText = "取消",
                    confirmText = "确定",
                    onCancel = { inputTarget = null },
                    onConfirm = {
                        // 渠道写 title，备注写 note，两者互不覆盖
                        if (inputTarget == "channel") title = inputDraft.trim() else note = inputDraft.trim()
                        inputTarget = null
                    }
                )
            },
            dismissButton = {}
        )
    }

    if (customOpen) {
        AlertDialog(
            onDismissRequest = { customOpen = false },
            containerColor = LedgerGlass.dialogSurface,
            shape = RoundedCornerShape(28.dp),
            title = {
                Column {
                    Text("自定义分类", color = Navy, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(3.dp))
                    Text("只用于这一笔，保存后不会保留", fontSize = 11.sp, color = Slate)
                }
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppBg)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    BasicTextField(
                        value = customDraft,
                        onValueChange = { customDraft = it.take(12) },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 14.sp, color = Navy),
                        cursorBrush = SolidColor(Navy),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner -> inner() }
                    )
                }
            },
            confirmButton = {
                DialogActionPills(
                    cancelText = "取消",
                    confirmText = "确定",
                    onCancel = { customOpen = false },
                    onConfirm = {
                        val name = customDraft.trim()
                        if (name.isNotEmpty()) {
                            customCategory = name
                            category = name
                            subCategory = null
                            expandedCategory = null
                        }
                        customOpen = false
                    },
                    enabled = customDraft.trim().isNotEmpty()
                )
            },
            dismissButton = {}
        )
    }

    if (showDatePicker) {
        LedgerDatePickerDialog(
            initialMillis = occurredAt,
            onDismiss = { showDatePicker = false },
            onConfirm = { millis ->
                val selected = Calendar.getInstance().apply { timeInMillis = millis }
                val now = Calendar.getInstance()
                occurredAt = Calendar.getInstance().apply {
                    set(selected.get(Calendar.YEAR), selected.get(Calendar.MONTH), selected.get(Calendar.DAY_OF_MONTH))
                    set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY))
                    set(Calendar.MINUTE, now.get(Calendar.MINUTE))
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                showDatePicker = false
            }
        )
    }

    if (currencyDialog) {
        CurrencyGridDialog(
            customCurrencies = customCurrencies,
            selected = if (currencyDialogForTarget) targetCurrency else currency,
            onSelect = {
                if (currencyDialogForTarget) {
                    targetCurrency = it
                } else {
                    // 只改记账币种，不联动外币币种，也不清空已填金额
                    currency = it
                }
                if (currencyDialogForTarget) foreignEdited = false
                currencyDialog = false
            },
            onDismiss = { currencyDialog = false }
        )
    }
}

@Composable
private fun CustomCategoryChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Filled.AddCircle,
            contentDescription = "自定义分类",
            tint = if (selected) Blue else Color(0xFFB5BCC7),
            modifier = Modifier.size(25.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) Navy else Color(0xFF8C8C8C),
            maxLines = 1,
            softWrap = false,
            letterSpacing = (-0.2).sp
        )
    }
}

@Composable
private fun CategoryChip(
    category: Category,
    selected: Boolean,
    showArrow: Boolean,
    expanded: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                category.icon,
                contentDescription = category.label,
                tint = if (selected) Blue else Color(0xFFB5BCC7),
                modifier = Modifier.size(25.dp)
            )
            if (showArrow) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 4.dp, y = 2.dp)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF0F2F5)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Color(0xFFB5BCC7),
                        modifier = Modifier
                            .size(8.dp)
                            .rotate(if (expanded) 180f else 0f)
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            category.label,
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) Navy else Color(0xFF8C8C8C),
            maxLines = 1,
            softWrap = false,
            letterSpacing = (-0.2).sp
        )
    }
}

@Composable
private fun FormPicker(value: String, placeholder: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        com.ledger.app.ui.i18n.RawText(
            value.ifBlank { placeholder },
            fontSize = 13.sp,
            color = if (value.isBlank()) Slate.copy(alpha = 0.7f) else Navy,
            maxLines = 2,
            lineHeight = 18.sp,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.size(8.dp))
        Icon(Icons.Filled.Edit, contentDescription = "输入", tint = Slate, modifier = Modifier.size(15.dp))
    }
}

@Composable
private fun FormRow(label: String, content: @Composable () -> Unit) {
    Column {
        Text(label, fontSize = 12.sp, color = Slate)
        Spacer(Modifier.height(6.dp))
        content()
    }
}


private fun formatAddDate(millis: Long): String {
    val locale = com.ledger.app.ui.i18n.I18n.language.locale
    val pattern = if (com.ledger.app.ui.i18n.I18n.isChinese) "yyyy年MM月dd日" else "MMM d, yyyy"
    return SimpleDateFormat(pattern, locale).format(Date(millis))
}
