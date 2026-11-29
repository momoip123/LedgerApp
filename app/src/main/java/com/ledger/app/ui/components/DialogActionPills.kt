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

/** 对话框底部的双选项胶囊：左侧取消，右侧主操作，和记账页支出/收入同一形态 */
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
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(AppBg)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(38.dp)
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onCancel),
            contentAlignment = Alignment.Center
        ) {
            Text(cancelText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Slate)
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(38.dp)
                .clip(RoundedCornerShape(50))
                .background(if (enabled) confirmColor else confirmColor.copy(alpha = 0.35f))
                .clickable(enabled = enabled, onClick = onConfirm),
            contentAlignment = Alignment.Center
        ) {
            Text(
                confirmText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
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
            .height(42.dp)
            .clip(RoundedCornerShape(50))
            .background(if (filled) color else AppBg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (filled) Color.White else Slate
        )
    }
}

/** 删除类操作：参考图那种上下两枚大胶囊，删除在上、取消在下 */
@Composable
fun StackedDangerActions(
    cancelText: String,
    confirmText: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    confirmColor: Color = Color(0xFFFF3B30)
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFFF1F2F5))
                .clickable(onClick = onConfirm),
            contentAlignment = Alignment.Center
        ) {
            Text(
                confirmText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = confirmColor
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFFF1F2F5))
                .clickable(onClick = onCancel),
            contentAlignment = Alignment.Center
        ) {
            Text(
                cancelText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF3F4650)
            )
        }
    }
}
