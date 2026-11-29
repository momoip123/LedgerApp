package com.ledger.app.ui.screens.currency

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import com.ledger.app.ui.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledger.app.data.model.CurrencyInfo
import com.ledger.app.data.model.nameOf
import com.ledger.app.data.model.symbolOf
import com.ledger.app.ui.LedgerState
import com.ledger.app.ui.components.CurrencyGridDialog
import com.ledger.app.ui.components.LedgerCard
import com.ledger.app.ui.components.TopContentInset
import com.ledger.app.ui.components.DialogActionPills
import com.ledger.app.ui.components.StackedDangerActions
import com.ledger.app.ui.theme.LedgerGlass
import com.ledger.app.ui.theme.glassPanel
import com.ledger.app.ui.theme.AppBg
import com.ledger.app.ui.theme.LineGray
import com.ledger.app.ui.theme.Mint
import com.ledger.app.ui.theme.Navy
import com.ledger.app.ui.theme.Slate
import com.ledger.app.ui.theme.SurfaceWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CurrencyScreen(
    state: LedgerState,
    onRefresh: () -> Unit,
    onSelectCurrency: (String) -> Unit,
    onAddCustom: (code: String, symbol: String, name: String, cnyPerUnit: Double) -> Unit,
    onRemoveCustom: (String) -> Unit,
    onScrolledChange: (Boolean) -> Unit = {}
) {
    var amountText by remember { mutableStateOf("1000") }
    var picker by remember { mutableStateOf(false) }
    var addDialog by remember { mutableStateOf(false) }
    var pendingRemoveCode by remember { mutableStateOf<String?>(null) }

    val target = state.converterCurrency
    val amount = amountText.replace(",", "").toDoubleOrNull() ?: 0.0
    val ratePerCny = if (target == "CNY") 1.0 else {
        val cnyPerUnit = state.rates.rates[target]?.takeIf { it > 0 }?.let { 1.0 / it }
            ?: state.customCurrencies.firstOrNull { it.code == target }?.cnyPerUnit
        if (cnyPerUnit == null || cnyPerUnit <= 0.0) 0.0 else 1.0 / cnyPerUnit
    }
    val converted = if (ratePerCny > 0.0) amount * ratePerCny else 0.0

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
        Spacer(Modifier.height(132.dp))
        LedgerCard {
            Column {
                Text("换算计算器", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
                Spacer(Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AppBg)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        BasicTextField(
                            value = amountText,
                            onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' }.take(10) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Navy),
                            cursorBrush = SolidColor(Navy),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.size(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Navy)
                            .clickable { picker = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("CNY", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                            Spacer(Modifier.size(4.dp))
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "↓ 自动换算 · 1 CNY ≈ ${String.format(Locale.CHINA, "%.2f", ratePerCny)} $target",
                    fontSize = 11.sp,
                    color = Slate,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Mint.copy(alpha = 0.15f))
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(String.format(Locale.CHINA, "%.2f", converted), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy)
                    }
                    Spacer(Modifier.size(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Mint)
                            .clickable { picker = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(target, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                            Spacer(Modifier.size(4.dp))
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    if (state.rates.online) "实时汇率 · ${formatUpdated(state.rates.updatedAt)} 更新" else "${state.rates.error ?: "未获取到汇率"}",
                    fontSize = 10.sp,
                    color = Slate
                )
            }
        }

        LedgerCard {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("实时汇率 · 1CNY", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Navy, modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(AppBg)
                            .clickable(onClick = onRefresh)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Refresh, contentDescription = "刷新", tint = Slate, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(if (state.rates.loading) "刷新中" else "刷新", fontSize = 11.sp, color = Slate)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                val codes = listOf("USD", "EUR", "JPY", "GBP", "HKD")
                codes.forEach { code ->
                    val unitPerCny = state.rates.rates[code]
                    RateRow(
                        symbol = symbolOf(code, state.customCurrencies),
                        code = code,
                        name = nameOf(code, state.customCurrencies),
                        value = if (unitPerCny == null) "—" else String.format(Locale.CHINA, "%.3f %s", unitPerCny, code)
                    )
                }
                state.customCurrencies.forEach { custom ->
                    RateRow(
                        symbol = custom.symbol,
                        code = custom.code,
                        name = custom.name,
                        value = String.format(Locale.CHINA, "%.3f %s", if (custom.cnyPerUnit == 0.0) 0.0 else 1.0 / custom.cnyPerUnit, custom.code),
                        onDelete = { pendingRemoveCode = custom.code }
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glassPanel(shape = RoundedCornerShape(50), shadow = 10.dp, strong = true)
                .padding(vertical = 14.dp)
                .clickable { addDialog = true },
            contentAlignment = Alignment.Center
        ) {
            Text("添加自定义货币", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Navy)
        }
    }

    pendingRemoveCode?.let { code ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingRemoveCode = null },
            containerColor = LedgerGlass.dialogSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("删除自定义货币？", color = Navy, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "$code：${com.ledger.app.ui.i18n.I18n.tr("删除后，历史账单仍会保留。")}",
                    fontSize = 13.sp,
                    color = Slate,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                StackedDangerActions(
                    cancelText = "取消",
                    confirmText = "删除",
                    onCancel = { pendingRemoveCode = null },
                    onConfirm = {
                        pendingRemoveCode?.let(onRemoveCustom)
                        pendingRemoveCode = null
                    }
                )
            },
            dismissButton = {}
        )
    }

    if (picker) {
        CurrencyGridDialog(
            customCurrencies = state.customCurrencies,
            selected = target,
            onSelect = {
                onSelectCurrency(it)
                picker = false
            },
            onDismiss = { picker = false }
        )
    }

    if (addDialog) {
        AddCurrencyDialog(
            onDismiss = { addDialog = false },
            onConfirm = { code, symbol, name, rate ->
                onAddCustom(code, symbol, name, rate)
                addDialog = false
            }
        )
    }
}

private fun formatUpdated(millis: Long): String =
    if (millis <= 0) "本机" else SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date(millis))

@Composable
private fun RateRow(symbol: String, code: String, name: String, value: String, onDelete: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("$symbol $code · $name", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Navy, modifier = Modifier.weight(1f))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Navy)
        if (onDelete != null) {
            Spacer(Modifier.size(6.dp))
            Icon(
                Icons.Filled.Delete,
                contentDescription = "删除",
                tint = Slate,
                modifier = Modifier
                    .size(16.dp)
                    .clickable(onClick = onDelete)
            )
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(LineGray.copy(alpha = 0.6f)))
}

@Composable
private fun AddCurrencyDialog(onDismiss: () -> Unit, onConfirm: (String, String, String, Double) -> Unit) {
    var code by remember { mutableStateOf("") }
    var symbol by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("") }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            val valid = code.length >= 2 && rate.toDoubleOrNull()?.let { it > 0 } == true
            DialogActionPills(
                cancelText = "取消",
                confirmText = "保存",
                onCancel = onDismiss,
                onConfirm = {
                    onConfirm(
                        code.uppercase(Locale.US),
                        symbol.ifBlank { code.uppercase(Locale.US) },
                        name.ifBlank { code.uppercase(Locale.US) },
                        rate.toDouble()
                    )
                },
                enabled = valid
            )
        },
        dismissButton = {},
        title = { Text("添加自定义货币", color = Navy, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogInput(code, "代码") { code = it.filter { c -> c.isLetter() }.take(4).uppercase(Locale.US) }
                DialogInput(symbol, "符号") { symbol = it.take(4) }
                DialogInput(name, "名称") { name = it.take(8) }
                DialogInput(rate, "1 单位该货币 = 多少 CNY") { rate = it.filter { c -> c.isDigit() || c == '.' }.take(8) }
            }
        },
        containerColor = LedgerGlass.dialogSurface
    )
}

@Composable
private fun DialogInput(value: String, placeholder: String, onChange: (String) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(AppBg)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(fontSize = 13.sp, color = Navy),
            cursorBrush = SolidColor(Navy),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                if (value.isEmpty()) Text(placeholder, fontSize = 12.sp, color = Slate.copy(alpha = 0.7f))
                inner()
            }
        )
    }
}
