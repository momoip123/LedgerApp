package com.ledger.app.ui.screens.tips

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledger.app.ui.LedgerState
import com.ledger.app.ui.TipUi
import com.ledger.app.ui.glass.GlassPillButton
import com.ledger.app.ui.theme.AppBg
import com.ledger.app.ui.theme.Blue
import com.ledger.app.ui.theme.LedgerGlass
import com.ledger.app.ui.theme.Navy
import com.ledger.app.ui.theme.Slate

/**
 * 「支持开发者」自愿打赏页。
 * 全部免费功能不受影响，这里只是可选的感谢通道：
 * 三个档位来自 Google Play 消耗型一次性商品（可重复打赏），本地还留了模拟按钮方便测试。
 */
@Composable
fun TipsScreen(
    state: LedgerState,
    tip: TipUi,
    onBack: () -> Unit,
    onBuy: (String) -> Unit,
    onSimulate: () -> Unit,
    onDismissThanks: () -> Unit,
    onDismissError: () -> Unit
) {
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(scroll)
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 150.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.9f))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = Navy,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.size(12.dp))
            Text("支持开发者", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Navy)
        }

        Spacer(Modifier.height(18.dp))

        // 谢谢卡片
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFFFFFFF), Color(0xFFF2F8FF))
                    )
                )
                .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(26.dp))
                .padding(20.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(Color(0xFFFFF4E5)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("☕", fontSize = 24.sp)
                    }
                    Spacer(Modifier.size(12.dp))
                    Column {
                        Text("请开发者喝杯咖啡", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Navy)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (state.supporter) "感谢你一直以来的支持 💙" else "核心功能永久免费、无广告",
                            fontSize = 11.sp,
                            color = Slate
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "记账、导出、Google Drive 归档与恢复，全部免费且不限次数，也没有广告打扰。" +
                        "如果它帮到了你，可以自愿请我喝杯咖啡——打赏完全可选，不会解锁任何额外功能。",
                    fontSize = 12.sp,
                    color = Slate,
                    lineHeight = 19.sp
                )
                if (state.supporter) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFEAF3FF))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = Blue,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text("已点亮「支持者」徽章", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Blue)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("自愿打赏档位", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Slate)
        Spacer(Modifier.height(8.dp))

        tip.products.forEach { product ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.92f))
                    .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(20.dp))
                    .clickable(enabled = !tip.buying) { onBuy(product.id) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(product.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Navy)
                    Spacer(Modifier.height(2.dp))
                    Text(product.blurb, fontSize = 11.sp, color = Slate, lineHeight = 16.sp)
                }
                Spacer(Modifier.size(10.dp))
                Text(
                    product.price,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Blue
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        if (tip.loading) {
            Text("正在读取 Google Play 商品价格…", fontSize = 10.sp, color = Slate)
            Spacer(Modifier.height(6.dp))
        } else if (tip.products.none { it.available }) {
            Text(
                "提示：这里的价格是兜底文案。在 Google Play Console 创建 tip_coffee / tip_meal / tip_super " +
                    "三个一次性商品并发布测试版后，会显示你账号所在地区的真实价格。",
                fontSize = 10.sp,
                color = Slate,
                lineHeight = 15.sp
            )
            Spacer(Modifier.height(10.dp))
        }

        if (tip.buying) {
            Text("正在等待 Google Play 返回结果…", fontSize = 10.sp, color = Blue)
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(10.dp))
        GlassPillButton(
            text = "本地模拟打赏成功（不上架前测试用）",
            onClick = onSimulate,
            modifier = Modifier.fillMaxWidth(),
            enabled = !tip.buying
        )

        Spacer(Modifier.height(10.dp))
        Text(
            "打赏会通过 Google Play 结算，支持再次购买同一档位；随时取消不会扣款。",
            fontSize = 10.sp,
            color = Slate,
            textAlign = TextAlign.Center,
            lineHeight = 15.sp,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (tip.justThanked) {
        AlertDialog(
            onDismissRequest = onDismissThanks,
            containerColor = LedgerGlass.dialogSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("谢谢你 ☕", color = Navy, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "已收到你的支持，这枚「支持者」徽章会一直留在「我的」页面。所有免费功能会继续不限次数开放。",
                    fontSize = 13.sp,
                    color = Slate,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(onClick = onDismissThanks) {
                    Text("好的", color = Blue, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    tip.error?.let { message ->
        AlertDialog(
            onDismissRequest = onDismissError,
            containerColor = LedgerGlass.dialogSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("打赏没有完成", color = Navy, fontWeight = FontWeight.Bold) },
            text = { Text(message, fontSize = 13.sp, color = Slate, lineHeight = 20.sp) },
            confirmButton = {
                TextButton(onClick = onDismissError) {
                    Text("知道了", color = Blue, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

/** 「我的」页里那枚小小的支持者标记 */
@Composable
fun SupporterBadge() {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xFFEAF3FF))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("💙 支持者", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Blue)
    }
}
