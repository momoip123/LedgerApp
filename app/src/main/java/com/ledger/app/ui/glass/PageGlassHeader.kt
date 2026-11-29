package com.ledger.app.ui.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ledger.app.ui.components.LedgerHeader

/**
 * 悬浮玻璃标题条：和参考视频一致，不再用整条全宽白板。
 * 背景是一枚横跨内容区的圆角胶囊，滚动后胶囊内渐显更浓的磨砂白膜；
 * 真正的 24dp 内容模糊由外层 LiquidGlassLayer 按相同圆角区域裁切。
 */
@Composable
fun PageGlassHeader(
    title: String,
    activated: Boolean,
    glassTop: Dp,
    modifier: Modifier = Modifier,
    horizontalInset: Dp = 14.dp,
    glassHeight: Dp = 56.dp,
    cornerRadius: Dp = 28.dp
) {
    val progress by animateFloatAsState(
        targetValue = if (activated) 1f else 0f,
        animationSpec = tween(220),
        label = "pageGlassHeader"
    )
    val opaqueFallback = !GlassPerformance.blurEnabled
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(glassTop + glassHeight + 6.dp)
            .drawWithContent {
                val left = horizontalInset.toPx()
                val top = glassTop.toPx()
                val width = size.width - left * 2
                if (width <= 0f) {
                    drawContent()
                    return@drawWithContent
                }
                val radius = CornerRadius(cornerRadius.toPx())
                // 胶囊底膜：未滚动时也有轻微玻璃感，滚动后加深
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = if (opaqueFallback) 0.98f else 0.12f + 0.24f * progress),
                        1f to Color.White.copy(alpha = if (opaqueFallback) 0.94f else 0.06f + 0.15f * progress)
                    ),
                    topLeft = Offset(left, top),
                    size = Size(width, glassHeight.toPx()),
                    cornerRadius = radius
                )
                // 内侧高光 + 1dp 白描边，形成清晰但轻薄的胶囊边
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.34f + 0.26f * progress),
                        1f to Color.White.copy(alpha = 0.18f + 0.12f * progress)
                    ),
                    topLeft = Offset(left, top),
                    size = Size(width, glassHeight.toPx()),
                    cornerRadius = radius,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawContent()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(glassHeight)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                LedgerHeader(title = title)
            }
        }
    }
}
