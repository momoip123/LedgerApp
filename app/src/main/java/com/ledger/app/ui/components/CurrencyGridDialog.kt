package com.ledger.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import com.ledger.app.ui.i18n.Text
import com.ledger.app.ui.components.DialogSinglePill
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledger.app.data.model.CurrencyInfo
import com.ledger.app.data.model.commonCurrencyCodes
import com.ledger.app.data.model.currencyNames
import com.ledger.app.data.model.nameOf
import com.ledger.app.data.model.symbolOf
import com.ledger.app.ui.i18n.I18n
import com.ledger.app.ui.theme.LedgerGlass
import com.ledger.app.ui.theme.AppBg
import com.ledger.app.ui.theme.Blue
import com.ledger.app.ui.theme.Mint
import com.ledger.app.ui.theme.MintSoft
import com.ledger.app.ui.theme.Navy
import com.ledger.app.ui.theme.Slate
import com.ledger.app.ui.theme.SurfaceWhite

/** 全球货币选择：三列圆角卡片网格，支持搜索与常用置顶 */
@Composable
fun CurrencyGridDialog(
    customCurrencies: List<CurrencyInfo>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LedgerGlass.dialogSurface,
        shape = RoundedCornerShape(28.dp),
        title = {
            Column {
                Text("选择货币", color = Navy, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Spacer(Modifier.height(3.dp))
                Text("全球 ${currencyNames.size} 种货币 · 常用置顶，可搜索", fontSize = 11.sp, color = Slate)
            }
        },
        text = {
            CurrencyGridContent(
                customCurrencies = customCurrencies,
                selected = selected,
                onSelect = onSelect
            )
        },
        confirmButton = {
            DialogSinglePill(text = "关闭", onClick = onDismiss)
        }
    )
}

@Composable
fun CurrencyGridContent(
    customCurrencies: List<CurrencyInfo>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    val allCodes = remember(customCurrencies) {
        (commonCurrencyCodes + currencyNames.keys.filter { it !in commonCurrencyCodes }.sorted() +
            customCurrencies.map { it.code }).distinct()
    }
    val filtered = remember(query, allCodes) {
        val q = query.trim()
        if (q.isBlank()) allCodes else allCodes.filter { code ->
            code.contains(q, true) || nameOf(code, customCurrencies).contains(q) ||
                symbolOf(code, customCurrencies).contains(q)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        CurrencySearchField(query) { query = it.take(12) }
        Spacer(Modifier.height(12.dp))
        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                Text("没有匹配的货币", fontSize = 13.sp, color = Slate)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                filtered.chunked(3).forEach { rowCodes ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        rowCodes.forEach { code ->
                            Box(Modifier.weight(1f)) {
                                CurrencyChip(
                                    code = code,
                                    symbol = symbolOf(code, customCurrencies),
                                    name = nameOf(code, customCurrencies),
                                    selected = code == selected,
                                    onClick = { onSelect(code) }
                                )
                            }
                        }
                        repeat(3 - rowCodes.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrencySearchField(
    initial: String = "",
    onValueChange: (String) -> Unit = {}
) {
    var text by remember { mutableStateOf(initial) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AppBg)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Search,
                contentDescription = null,
                tint = Slate,
                modifier = Modifier.size(16.dp).align(Alignment.CenterVertically)
            )
            Spacer(Modifier.size(8.dp))
            Box(Modifier.weight(1f).align(Alignment.CenterVertically)) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it; onValueChange(it) },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, color = Navy),
                    cursorBrush = SolidColor(Navy),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (text.isEmpty()) Text("搜索货币代码或名称", fontSize = 12.sp, lineHeight = 18.sp, color = Slate.copy(alpha = 0.7f))
                        inner()
                    }
                )
            }
        }
    }
}

@Composable
private fun CurrencyChip(
    code: String,
    symbol: String,
    name: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp)
            .shadow(
                6.dp,
                RoundedCornerShape(20.dp),
                clip = false,
                ambientColor = Color(0x10000000),
                spotColor = Color(0x0A000000)
            )
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (selected) {
                    Brush.verticalGradient(listOf(Blue.copy(alpha = 0.20f), Blue.copy(alpha = 0.12f)))
                } else {
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.74f), Color(0xFFF8FBFF).copy(alpha = 0.56f))
                    )
                }
            )
            .border(1.dp, if (selected) Blue else Color.White.copy(alpha = 0.62f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Box(
                modifier = Modifier
                    .size(23.dp)
                    .clip(CircleShape)
                    .background(if (selected) Blue.copy(alpha = 0.18f) else Navy.copy(alpha = 0.06f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    symbol,
                    fontSize = if (symbol.length > 3) 7.sp else if (symbol.length > 2) 9.sp else 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Navy,
                    maxLines = 1
                )
            }
            Spacer(Modifier.size(5.dp))
            Text(code, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
            if (selected) {
                Spacer(Modifier.size(2.dp))
                Icon(Icons.Filled.Check, contentDescription = null, tint = Mint, modifier = Modifier.size(11.dp))
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            name,
            fontSize = 9.sp,
            color = Slate,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
