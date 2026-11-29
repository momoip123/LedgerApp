package com.ledger.app.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer

/** 全局背景图层，供 GlassCard / FloatingGlassNav 取用做真实背景模糊 */
val LocalGlassBackdrop = staticCompositionLocalOf<GraphicsLayer?> { null }

/**
 * 全局背景容器
 * 结构：柔和渐变 → 三团柔光 → 半透明白色雾面遮罩 → APP 内容。
 * 只有装饰背景会被录制成图层，内容区不会进入图层，避免重复绘制与递归。
 */
@Composable
fun GlobalGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val blurEnabled = GlassPerformance.blurEnabled
    val backdrop = rememberGraphicsLayer()

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    if (blurEnabled) {
                        backdrop.record { this@drawWithContent.drawContent() }
                        drawLayer(backdrop)
                    } else {
                        drawContent()
                    }
                }
                .drawBehind {
                    // 1) 浅蓝 → 浅紫 → 薄荷，柔和过渡
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color(0xFFEDF4FF),
                            0.46f to Color(0xFFF5F6FF),
                            0.78f to Color(0xFFF2F0FF),
                            1f to Color(0xFFEFFBF7)
                        )
                    )
                    // 2) 低透明度柔光，给玻璃卡片提供可透出的颜色
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFF8CC7FF).copy(alpha = 0.34f), Color.Transparent),
                            center = Offset(size.width * 0.86f, size.height * 0.08f),
                            radius = size.width * 0.86f
                        ),
                        radius = size.width * 0.86f,
                        center = Offset(size.width * 0.86f, size.height * 0.08f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFB7A8FF).copy(alpha = 0.26f), Color.Transparent),
                            center = Offset(size.width * 0.06f, size.height * 0.38f),
                            radius = size.width * 0.78f
                        ),
                        radius = size.width * 0.78f,
                        center = Offset(size.width * 0.06f, size.height * 0.38f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFF8FE9D2).copy(alpha = 0.26f), Color.Transparent),
                            center = Offset(size.width * 0.92f, size.height * 0.86f),
                            radius = size.width * 0.72f
                        ),
                        radius = size.width * 0.72f,
                        center = Offset(size.width * 0.92f, size.height * 0.86f)
                    )
                }
        )
        // 3) 半透明白色雾面遮罩：只是颜色层，不添加 pointerInput，不拦截触摸
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.16f),
                                Color.White.copy(alpha = 0.08f),
                                Color.White.copy(alpha = 0.02f)
                            )
                        )
                    )
                }
        )
        CompositionLocalProvider(LocalGlassBackdrop provides if (blurEnabled) backdrop else null) {
            content()
        }
    }
}
