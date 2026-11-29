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
    val BlurRadius: Dp = 24.dp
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
                    // 只做内容模糊，不铺任何白色背景板
                    if (useBackdropBlur && backdrop != null) {
                        blurLayer.record { drawLayer(backdrop) }
                        clipRect(right = size.width, bottom = size.height) {
                            translate(left = -position.x, top = -position.y) {
                                drawLayer(blurLayer)
                            }
                        }
                    }
                    // 旧系统没有实时模糊时，才用不透明浅色兜底保证文字可读
                    if (!blurred) {
                        drawRect(
                            color = Color(0xFFF4F7FB).copy(alpha = 0.97f * progress)
                        )
                    }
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
