package com.ledger.app.ui.glass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledger.app.ui.theme.Mint
import com.ledger.app.ui.theme.MintSoft
import com.ledger.app.ui.theme.Navy
import com.ledger.app.ui.theme.Slate

/**
 * 设计系统预览页：只用于验证新组件，不接入现有业务导航。
 * 测试通过后，再把旧 Card / Button / BottomBar 逐页替换成这些组件。
 */
@Composable
fun GlassDesignPreview() {
    var selected by remember { mutableStateOf(0) }
    GlobalGlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text("Glass Ledger", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
            Spacer(Modifier.height(4.dp))
            Text("毛玻璃 + 轻拟态 · 全局设计系统", fontSize = 13.sp, color = ColorSecondary)
            Spacer(Modifier.height(18.dp))

            GlassCard {
                Column {
                    Text("本月支出", fontSize = 11.sp, color = ColorSecondary)
                    Spacer(Modifier.height(4.dp))
                    Text("¥ 6,482.00", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassPillButton("记一笔", onClick = {}, primary = true)
                        GlassPillButton("查看账单", onClick = {})
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            GlassCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .padding(end = 12.dp)
                    ) {
                        Text("餐饮", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Navy)
                    }
                    Spacer(Modifier.height(2.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("今日 3 笔 · 预算剩余 42%", fontSize = 12.sp, color = ColorSecondary)
                    }
                    Text("¥ 126.00", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Navy)
                }
            }
            Spacer(Modifier.weight(1f))
        }

        FloatingGlassNav(
            items = listOf(
                GlassNavItem(Icons.Filled.Home, "首页"),
                GlassNavItem(Icons.Filled.ReceiptLong, "账单"),
                GlassNavItem(Icons.Filled.BarChart, "统计"),
                GlassNavItem(Icons.Filled.CurrencyExchange, "货币"),
                GlassNavItem(Icons.Filled.Person, "我的", badge = 3)
            ),
            selectedIndex = selected,
            onSelect = { selected = it },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

private val ColorSecondary = androidx.compose.ui.graphics.Color(0xFF465266)
