package com.ledger.app.ui.glass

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledger.app.ui.theme.Navy

/**
 * 吸顶毛玻璃导航预览页：只用于验证滚动切换，不接入业务导航。
 * scrolled = false 展示顶部透明态；true 展示滚过 50dp 后的毛玻璃态。
 */
@Composable
fun StickyHeaderPreview(scrolled: Boolean) {
    GlobalGlassBackground {
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = if (scrolled) 4 else 0)
        val offset by remember {
            derivedStateOf {
                if (listState.firstVisibleItemIndex > 0) Int.MAX_VALUE
                else listState.firstVisibleItemScrollOffset
            }
        }
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 112.dp, bottom = 130.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                repeat(10) { index ->
                    item {
                        GlassCard {
                            Column {
                                Text(
                                    if (index == 0) "本月支出" else "账目 ${index + 1}",
                                    fontSize = 11.sp,
                                    color = Secondary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    if (index == 0) "¥ 6,482.00" else "¥ ${(128 + index * 37)}.00",
                                    fontSize = if (index == 0) 26.sp else 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Navy
                                )
                            }
                        }
                    }
                }
            }

            StickyGlassHeader(
                scrollOffset = offset,
                parentBlurred = true,
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Glass Ledger", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
                    }
                    Text("11月", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Navy)
                }
            }

            FloatingGlassNav(
                items = listOf(
                    GlassNavItem(Icons.Filled.Home, "首页"),
                    GlassNavItem(Icons.Filled.ReceiptLong, "账单"),
                    GlassNavItem(Icons.Filled.BarChart, "统计"),
                    GlassNavItem(Icons.Filled.CurrencyExchange, "货币"),
                    GlassNavItem(Icons.Filled.Person, "我的", badge = 3)
                ),
                selectedIndex = 0,
                onSelect = {},
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

private val Secondary = androidx.compose.ui.graphics.Color(0xFF465266)
