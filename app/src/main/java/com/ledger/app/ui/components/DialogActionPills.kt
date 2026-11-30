package com.ledger.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledger.app.ui.i18n.Text
import com.ledger.app.ui.theme.AppBg
import com.ledger.app.ui.theme.Navy
import com.ledger.app.ui.theme.Slate

/** 对话框底部左右并排的浅色胶囊：左取消为中性灰，右操作使用对应语义色的浅底+深字 */
@Composable
fun DialogActionPills(
    cancelText: String,
    confirmText: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    confirmColor: Color = Navy,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFFF2F3F4))
                .clickable(onClick = onCancel),
            contentAlignment = Alignment.Center
        ) {
            Text(cancelText, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF333A45))
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    if (enabled) confirmColor.copy(alpha = 0.12f) else confirmColor.copy(alpha = 0.06f)
                )
                .clickable(enabled = enabled, onClick = onConfirm),
            contentAlignment = Alignment.Center
        ) {
            Text(
                confirmText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) confirmColor else confirmColor.copy(alpha = 0.4f)
            )
        }
    }
}

/** 单操作对话框的整条胶囊按钮 */
@Composable
fun DialogSinglePill(
    text: String,
    onClick: () -> Unit,
    color: Color = Navy,
    filled: Boolean = false
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(50))
            .background(if (filled) color.copy(alpha = 0.12f) else Color(0xFFF1F2F5))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = if (filled) color else Color(0xFF3F4650)
        )
    }
}

/** 删除类操作：左右并排，删除浅粉底红字，取消浅灰底深灰字 */
@Composable
fun StackedDangerActions(
    cancelText: String,
    confirmText: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    confirmColor: Color = Color(0xFFF2543D)
) {
    DialogActionPills(
        cancelText = cancelText,
        confirmText = confirmText,
        onCancel = onCancel,
        onConfirm = onConfirm,
        confirmColor = confirmColor
    )
}
