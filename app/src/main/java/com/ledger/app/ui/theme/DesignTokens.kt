package com.ledger.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Ledger Glass Design System
 * Glassmorphism + Soft UI 全局设计令牌（Compose 版，与 design-tokens.css 一一对应）
 */
object LedgerGlass {
    // ---- 毛玻璃表面 ----
    val surfaceTop = Color(0xE6FFFFFF)      // 90% 白
    val surfaceBottom = Color(0xC2FFFFFF)   // 76% 白
    val surfaceStrong = Color(0xF7FFFFFF)   // 97% 白，用于滑动行、弹窗
    val dialogSurface = Color(0xFAFFFFFF)
    val border = Color(0xB3FFFFFF)          // 70% 白玻璃边
    val innerHi = Color(0x8FFFFFFF)
    val innerLo = Navy.copy(alpha = 0.045f)

    // ---- 轻拟态阴影 ----
    val shadowLight = Color(0x33FFFFFF)     // 左上高光
    val shadowDark = Navy.copy(alpha = 0.12f) // 右下柔和投影
    val shadowDeep = Navy.copy(alpha = 0.16f)
    val pageShadow = Navy.copy(alpha = 0.06f)

    // ---- 圆角 ----
    val radiusCard = 26.dp
    val radiusDialog = 30.dp
    val radiusField = 18.dp
    val radiusPill = 50.dp

    // ---- 间距 / 模糊 ----
    val gap = 12.dp
    val padCard = 18.dp
    val blur = 26.dp

    // ---- 底层渐变 ----
    val bgTop = Color(0xFFEDF5FF)
    val bgMid = Color(0xFFF8FBFF)
    val bgBottom = Color(0xFFEFFBF7)
    val glowBlue = Color(0xFF7CC4FF)
    val glowMint = Color(0xFF7FEBD0)
    val glowCoral = Color(0xFFFFC0AE)
}

/** 全局背景：淡蓝 → 冷白 → 淡薄荷渐变 + 三团柔光，让玻璃卡片有可透出的颜色 */
fun Modifier.ledgerBackdrop(): Modifier = drawBehind {
    drawRect(
        Brush.verticalGradient(
            0f to LedgerGlass.bgTop,
            0.42f to LedgerGlass.bgMid,
            1f to LedgerGlass.bgBottom
        )
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(LedgerGlass.glowBlue.copy(alpha = 0.34f), Color.Transparent),
            center = Offset(size.width * 0.88f, size.height * 0.10f),
            radius = size.width * 0.78f
        ),
        radius = size.width * 0.78f,
        center = Offset(size.width * 0.88f, size.height * 0.10f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(LedgerGlass.glowMint.copy(alpha = 0.30f), Color.Transparent),
            center = Offset(size.width * 0.10f, size.height * 0.48f),
            radius = size.width * 0.82f
        ),
        radius = size.width * 0.82f,
        center = Offset(size.width * 0.10f, size.height * 0.48f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(LedgerGlass.glowCoral.copy(alpha = 0.24f), Color.Transparent),
            center = Offset(size.width * 0.92f, size.height * 0.82f),
            radius = size.width * 0.72f
        ),
        radius = size.width * 0.72f,
        center = Offset(size.width * 0.92f, size.height * 0.82f)
    )
}

/** 毛玻璃面板：半透明白渐变 + 白边 + 柔和外阴影 + 内高光 */
fun Modifier.glassPanel(
    shape: Shape = RoundedCornerShape(LedgerGlass.radiusCard),
    shadow: Dp = 14.dp,
    strong: Boolean = false
): Modifier = this
    .shadow(
        elevation = shadow,
        shape = shape,
        ambientColor = LedgerGlass.shadowLight,
        spotColor = if (strong) LedgerGlass.shadowDeep else LedgerGlass.shadowDark
    )
    .clip(shape)
    .background(
        Brush.verticalGradient(
            listOf(
                if (strong) LedgerGlass.surfaceStrong else LedgerGlass.surfaceTop,
                if (strong) LedgerGlass.surfaceStrong.copy(alpha = 0.88f) else LedgerGlass.surfaceBottom
            )
        )
    )
    .border(1.dp, LedgerGlass.border, shape)
    .softInnerEdge(shape)

/** 轻拟态内阴影：内侧顶部白高光、底部极淡深色，模拟玻璃厚度 */
fun Modifier.softInnerEdge(shape: Shape): Modifier = drawWithContent {
    drawContent()
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.55f),
                Color.Transparent,
                LedgerGlass.shadowDark.copy(alpha = 0.35f)
            )
        ),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(
            x = if (shape is RoundedCornerShape) {
                // 近似取圆角，仅用于描边
                22.dp.toPx()
            } else 22.dp.toPx(),
            y = 22.dp.toPx()
        ),
        style = Stroke(width = 1.dp.toPx())
    )
}
