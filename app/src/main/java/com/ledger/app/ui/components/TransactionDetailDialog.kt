package com.ledger.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledger.app.data.local.TransactionEntity
import com.ledger.app.data.model.Category
import com.ledger.app.data.model.TransactionType
import com.ledger.app.data.model.categoryOf
import com.ledger.app.data.model.formatAmount
import com.ledger.app.data.model.formatSigned
import com.ledger.app.data.model.nameOf
import com.ledger.app.data.model.symbolOf
import com.ledger.app.ui.i18n.I18n
import com.ledger.app.ui.i18n.Text
import com.ledger.app.ui.components.DialogActionPills
import com.ledger.app.ui.theme.LedgerGlass
import com.ledger.app.ui.theme.AppBg
import com.ledger.app.ui.theme.Coral
import com.ledger.app.ui.theme.Mint
import com.ledger.app.ui.theme.Navy
import com.ledger.app.ui.theme.Slate
import com.ledger.app.ui.theme.SurfaceWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TransactionDetailDialog(
    item: TransactionEntity,
    customCurrencies: List<com.ledger.app.data.model.CurrencyInfo>,
    onClose: () -> Unit,
    onEdit: () -> Unit
) {
    val type = TransactionType.valueOf(item.type)
    val symbol = symbolOf(item.currency, customCurrencies)
    val locale = com.ledger.app.ui.i18n.I18n.language.locale
    val withTime = com.ledger.app.data.model.hasTimeOfDay(item.occurredAt)
    val timePattern = when {
        com.ledger.app.ui.i18n.I18n.isChinese && withTime -> "yyyy年M月d日 HH:mm:ss"
        com.ledger.app.ui.i18n.I18n.isChinese -> "yyyy年M月d日"
        withTime -> "MMM d, yyyy HH:mm:ss"
        else -> "MMM d, yyyy"
    }
    val time = SimpleDateFormat(timePattern, locale).format(Date(item.occurredAt))
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = LedgerGlass.dialogSurface,
        shape = RoundedCornerShape(28.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryBubble(categoryOf(item.category), size = 38.dp, iconSize = 18.dp)
                Spacer(Modifier.size(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (type == TransactionType.EXPENSE) "消费金额" else "收入金额", fontSize = 12.sp, color = Slate)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        formatSigned(item.amountMinor, type, symbol),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (type == TransactionType.INCOME) Mint else Coral
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailLine("记账时间", time)
                DetailLine(I18n.tr("消费渠道"), item.title.ifBlank { I18n.tr("未填写") })
                // 备注不再使用整行大灰框，压缩内边距并限制行数
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppBg)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("备注", fontSize = 11.sp, color = Slate)
                    Spacer(Modifier.height(4.dp))
                    val displayNote = item.note
                    if (displayNote.isBlank()) {
                        Text(
                            "未填写",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Navy,
                            lineHeight = 17.sp
                        )
                    } else {
                        com.ledger.app.ui.i18n.RawText(
                            displayNote,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Navy,
                            lineHeight = 17.sp
                        )
                    }
                }
                DetailLine("记账币种", "$symbol ${item.currency} · ${nameOf(item.currency, customCurrencies)}")
                if (item.dualCurrency && item.quoteCurrency.isNotBlank()) {
                    DetailLine(
                        "第二币种",
                        "${formatAmount(item.quoteAmountMinor, true, symbolOf(item.quoteCurrency, customCurrencies))} ${item.quoteCurrency} · ${nameOf(item.quoteCurrency, customCurrencies)}"
                    )
                }
                if (item.currency != "CNY") {
                    DetailLine("折合人民币", formatAmount(item.cnyCents))
                }
            }
        },
        confirmButton = {
            DialogActionPills(
                cancelText = "关闭",
                confirmText = "编辑",
                onCancel = onClose,
                onConfirm = onEdit,
                confirmColor = androidx.compose.ui.graphics.Color(0xFFF2543D)
            )
        },
        dismissButton = {}
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppBg)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 11.sp, color = Slate, modifier = Modifier.width(64.dp))
        com.ledger.app.ui.i18n.RawText(
            value,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Navy,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
