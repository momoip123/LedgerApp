package com.ledger.app.ui.glass

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ledger.app.ui.theme.LedgerGlass

/**
 * 全局毛玻璃卡片。
 *
 * - 真实背景模糊：从 [LocalGlassBackdrop] 取全局背景图层，裁到卡片范围后模糊；
 * - 低端机/旧系统：关闭模糊，退化为不透明浅灰表面，避免掉帧；
 * - 文字对比度：外部内容应使用 Navy(#0F2A44) 或更深色，不使用浅灰正文；
 * - 点击穿透：本组件只负责绘制，不添加 pointerInput，内部按钮照常可点。
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(LedgerGlass.radiusCard),
    contentPadding: PaddingValues = PaddingValues(LedgerGlass.padCard),
    blurRadius: Dp = 18.dp,
    content: @Composable () -> Unit
) {
    val backdrop = LocalGlassBackdrop.current
    val useBlur = GlassPerformance.blurEnabled && backdrop != null
    val blurLayer = rememberGraphicsLayer()
    val density = LocalDensity.current
    val radiusPx = with(density) { blurRadius.toPx() }
    if (useBlur) {
        blurLayer.renderEffect = BlurEffect(radiusPx, radiusPx, TileMode.Clamp)
    }
    var position by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { position = it.positionInRoot() }
            .shadow(
                elevation = if (useBlur) 16.dp else 8.dp,
                shape = shape,
                ambientColor = Color.White.copy(alpha = 0.34f),
                spotColor = LedgerGlass.shadowDark
            )
            .clip(shape)
            .drawWithContent {
                if (useBlur && backdrop != null) {
                    blurLayer.record { drawLayer(backdrop) }
                    translate(left = -position.x, top = -position.y) {
                        drawLayer(blurLayer)
                    }
                }
                // 半透明白色玻璃层；降级时不透明，保证性能与可读性
                drawRect(
                    if (useBlur) {
                        // 更透的白玻璃膜，让背景柔光与模糊层透出来（参考图 5 的磨砂质感）
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.62f),
                                Color(0xFFF8FBFF).copy(alpha = 0.46f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.78f),
                                Color(0xFFF8FBFF).copy(alpha = 0.64f)
                            )
                        )
                    }
                )
                // 内侧高光 + 淡内阴影，模拟玻璃厚度
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.56f),
                            Color.Transparent,
                            LedgerGlass.shadowDark.copy(alpha = 0.35f)
                        )
                    ),
                    cornerRadius = CornerRadius(LedgerGlass.radiusCard.toPx(), LedgerGlass.radiusCard.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawContent()
            }
            .border(1.dp, LedgerGlass.border, shape)
            .padding(contentPadding)
    ) {
        content()
    }
}
