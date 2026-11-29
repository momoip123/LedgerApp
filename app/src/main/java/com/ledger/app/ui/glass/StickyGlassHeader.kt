package com.ledger.app.ui.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.ledger.app.ui.theme.LineGray

/**
 * 滚动吸顶毛玻璃导航栏（原生 Compose 版）。
 *
 * 顶部完全透明；向上滚动超过 [threshold] 后渐显半透明白玻璃 + 12dp 高斯模糊
 * + 1dp 淡边框，并覆盖状态栏安全区。低端机自动退化为不透明浅灰。
 *
 * 用法一（推荐，直接接 LazyListState / ScrollState）：
 * ```
 * val offset by remember { derivedStateOf {
 *     if (listState.firstVisibleItemIndex > 0) Int.MAX_VALUE
 *     else listState.firstVisibleItemScrollOffset
 * } }
 * StickyGlassHeader(scrollOffset = offset) { ... }
 * ```
 *
 * 用法二（已有 boolean 滚动状态）：
 * `StickyGlassHeader(activated = scrolled) { ... }`
 *
 * 本组件只占顶部一条区域并设置 zIndex(100)，内容区下方需要预留
 * statusBar + header 高度（可用 [StickyGlassHeaderDefaults.ContentInset]）。
 */
object StickyGlassHeaderDefaults {
    val Threshold: Dp = 50.dp
    val BlurRadius: Dp = 18.dp
    val ContentInset: Dp = 92.dp
}

@Composable
fun StickyGlassHeader(
    scrollOffset: Int,
    modifier: Modifier = Modifier,
    threshold: Dp = StickyGlassHeaderDefaults.Threshold,
    parentBlurred: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val thresholdPx = with(LocalDensity.current) { threshold.roundToPx() }
    StickyGlassHeader(
        activated = scrollOffset >= thresholdPx,
        modifier = modifier,
        parentBlurred = parentBlurred,
        content = content
    )
}

@Composable
fun StickyGlassHeader(
    activated: Boolean,
    modifier: Modifier = Modifier,
    parentBlurred: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val progress by animateFloatAsState(
        targetValue = if (activated) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "stickyGlassHeader"
    )
    val backdrop = LocalGlassBackdrop.current
    val useBackdropBlur = GlassPerformance.blurEnabled && backdrop != null
    // parentBlurred 表示外层（如 LiquidGlassLayer）已经对内容做真实模糊，
        // 此时本组件只负责半透明白玻璃，不重复录制图层。
        val blurred = parentBlurred || (GlassPerformance.blurEnabled && useBackdropBlur)
    val blurLayer = rememberGraphicsLayer()
    val radiusPx = with(LocalDensity.current) { StickyGlassHeaderDefaults.BlurRadius.toPx() }
    if (useBackdropBlur) {
        blurLayer.renderEffect = BlurEffect(radiusPx, radiusPx, TileMode.Clamp)
    }
    var position by remember { mutableStateOf(Offset.Zero) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(100f)
            .onGloballyPositioned { position = it.positionInRoot() }
            .drawWithContent {
                if (progress > 0f) {
                    // 1) 真实背景模糊：从全局背景图层裁出导航栏区域
                    if (useBackdropBlur && backdrop != null) {
                        blurLayer.record { drawLayer(backdrop) }
                        clipRect(right = size.width, bottom = size.height) {
                            translate(left = -position.x, top = -position.y) {
                                drawLayer(blurLayer)
                            }
                        }
                    }
                    // 2) 半透明白玻璃：上浓下淡，让下方的真实模糊透出来
                    // 之前顶部 0.86 的白膜几乎盖住模糊，看起来像纯白挡板；
                    // 这里压低到 0.58，并让 alpha 一路降到 0.14，保留磨砂透视感。
                    val topAlpha = if (blurred) 0.58f else 0.98f
                    val midAlpha = if (blurred) 0.40f else 0.94f
                    val bottomAlpha = if (blurred) 0.14f else 0.82f
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = topAlpha * progress),
                            0.56f to Color.White.copy(alpha = midAlpha * progress),
                            0.86f to Color.White.copy(alpha = bottomAlpha * progress),
                            1f to Color.White.copy(alpha = 0.04f * progress)
                        )
                    )
                    // 3) 玻璃顶部内高光 + 底部极淡分隔线
                    drawRect(
                        color = Color.White.copy(alpha = 0.10f * progress),
                        topLeft = Offset.Zero,
                        size = Size(size.width, 1.dp.toPx())
                    )
                    drawRect(
                        color = LineGray.copy(alpha = 0.16f * progress),
                        topLeft = Offset(0f, size.height - 1.dp.toPx()),
                        size = Size(size.width, 1.dp.toPx())
                    )
                }
                drawContent()
            }
    ) {
        // 背景铺到状态栏后面，内容从状态栏下方开始
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
            content = content
        )
    }
}
