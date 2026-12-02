package com.ledger.app.ui.glass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import com.ledger.app.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ledger.app.ui.theme.Blue
import com.ledger.app.ui.theme.LedgerGlass

data class GlassNavItem(
    val icon: ImageVector,
    val label: String,
    val badge: Int = 0
)

/**
 * 悬浮式底部导航。
 * - 胶囊形、半透明玻璃、真实背景模糊（不支持时退化为不透明浅灰）；
 * - 选中项为浅色胶囊，图标和文字使用品牌色；
 * - 容器只负责布局和绘制，只有每个 Tab 自身 clickable，不遮挡内容点击；
 * - 通过 navigationBars insets 做 safe-area 适配，底栏不会压住系统手势条。
 */
@Composable
fun FloatingGlassNav(
    items: List<GlassNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    brandColor: Color = Blue
) {
    if (items.isEmpty()) return
    val shape = RoundedCornerShape(30.dp)
    val backdrop = LocalGlassBackdrop.current
    val useBlur = GlassPerformance.blurEnabled && backdrop != null
    val blurLayer = rememberGraphicsLayer()
    val density = LocalDensity.current
    val radiusPx = with(density) { 22.dp.toPx() }
    if (useBlur) blurLayer.renderEffect = BlurEffect(radiusPx, radiusPx, TileMode.Clamp)
    var position by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .zIndex(20f)
            .onGloballyPositioned { position = it.positionInRoot() }
            .shadow(
                elevation = 18.dp,
                shape = shape,
                ambientColor = Color.White.copy(alpha = 0.30f),
                spotColor = LedgerGlass.shadowDeep
            )
            .clip(shape)
            .drawWithContent {
                if (useBlur && backdrop != null) {
                    blurLayer.record { drawLayer(backdrop) }
                    translate(left = -position.x, top = -position.y) {
                        drawLayer(blurLayer)
                    }
                }
                if (useBlur) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.82f),
                                Color.White.copy(alpha = 0.70f),
                                Color.White.copy(alpha = 0.62f)
                            )
                        )
                    )
                } else {
                    drawRect(color = GlassPerformance.fallbackSurface)
                }
                drawContent()
            }
            .border(1.dp, LedgerGlass.border, shape)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            val tabWidth = maxWidth / items.size
            val pillX by animateDpAsState(
                targetValue = tabWidth * selectedIndex + 4.dp,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 380f),
                label = "glassNavPill"
            )
            // 选中态：浅品牌色胶囊，不接收点击
            Box(
                modifier = Modifier
                    .offset(x = pillX, y = 0.dp)
                    .width(tabWidth - 8.dp)
                    .fillMaxHeight()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(brandColor.copy(alpha = 0.13f))
            )
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                items.forEachIndexed { index, item ->
                    val active = index == selectedIndex
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(index) },
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box {
                            Icon(
                                item.icon,
                                contentDescription = item.label,
                                tint = if (active) brandColor else Color(0xFF5B6472),
                                modifier = Modifier.size(19.dp)
                            )
                            if (item.badge > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 8.dp, y = (-6).dp)
                                        .size(15.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFE23D3D)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        if (item.badge > 9) "9+" else item.badge.toString(),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(1.dp))
                        Text(
                            com.ledger.app.ui.i18n.I18n.navLabel(item.label),
                            fontSize = 10.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) brandColor else Color(0xFF5B6472)
                        )
                    }
                }
            }
        }
    }
}
