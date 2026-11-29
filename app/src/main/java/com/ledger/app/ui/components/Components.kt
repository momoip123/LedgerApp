package com.ledger.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.ledger.app.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledger.app.data.model.Category
import com.ledger.app.ui.theme.BannerBg
import com.ledger.app.ui.theme.Blue
import com.ledger.app.ui.theme.LineGray
import com.ledger.app.ui.theme.Mint
import com.ledger.app.ui.theme.Navy
import com.ledger.app.ui.theme.Slate
import com.ledger.app.ui.theme.SurfaceWhite
import com.ledger.app.ui.theme.LedgerGlass
import com.ledger.app.ui.theme.glassPanel
import com.ledger.app.ui.glass.GlassPerformance
import com.ledger.app.ui.glass.GlassCard
import kotlin.math.abs

val NumberFont = FontFamily.SansSerif

/** 顶部悬浮玻璃栏预留高度（状态栏 + 标题区） */
val TopContentInset = 92.dp

@Composable
fun LedgerCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit
) {
    val glassShape = RoundedCornerShape(LedgerGlass.radiusCard)
    GlassCard(
        modifier = modifier,
        shape = glassShape,
        contentPadding = padding,
        blurRadius = 24.dp
    ) {
        content()
    }
}

@Composable
fun LedgerHeader(title: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = androidx.compose.ui.text.TextStyle(
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = Color(0xFF0E2238),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
@Composable
fun MintBanner(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BannerBg)
            .border(1.dp, Mint.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Outlined.Shield,
            contentDescription = null,
            tint = Navy,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Spacer(Modifier.size(8.dp))
        Text(text, fontSize = 12.sp, lineHeight = 20.sp, color = Navy)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
        Spacer(Modifier.weight(1f))
        action?.invoke()
    }
}

@Composable
fun CategoryBubble(category: Category, size: Dp = 42.dp, iconSize: Dp = 19.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(category.background),
        contentAlignment = Alignment.Center
    ) {
        Icon(category.icon, contentDescription = category.label, tint = category.tint, modifier = Modifier.size(iconSize))
    }
}

/** 勾选式开关：启用显示蓝色对勾，关闭为空圈 */
@Composable
fun CheckToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (checked) Blue else Color.White.copy(alpha = 0.78f))
            .border(
                1.dp,
                if (checked) Blue else Slate.copy(alpha = 0.28f),
                CircleShape
            )
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                Icons.Filled.Check,
                contentDescription = "已启用",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

enum class BottomTab(val label: String, val icon: ImageVector) {
    // 底栏图标统一替换为同一 Material 图标库的 Solid Rounded 面性圆角版本
    HOME("账单", Icons.Rounded.ReceiptLong),
    ADD("记账", Icons.Rounded.Add),
    STATS("统计", Icons.Rounded.PieChart),
    CURRENCY("货币", Icons.Rounded.CurrencyExchange),
    PROFILE("我的", Icons.Rounded.Person)
}

/**
 * iOS 玻璃液态风格底栏：半透明多层渐变 + 顶部高光描边 + 柔和投影。
 * 记账入口不再放在底栏，改为首页右下角悬浮加号。
 */
@Composable
fun BottomBar(
    selected: BottomTab,
    onSelect: (BottomTab) -> Unit,
    scrolled: Boolean = false,
    onAdd: () -> Unit = {}
) {
    val tabs = remember { listOf(BottomTab.HOME, BottomTab.STATS, BottomTab.CURRENCY, BottomTab.PROFILE) }
    val selectedColor = Color(0xFF1A6BFF)
    val idleColor = Color(0xFF4A4A4A)
    var dragTotal by remember { mutableFloatStateOf(0f) }
    val selectedIndex = tabs.indexOf(selected).coerceAtLeast(0)
    val visualIndex = when (selected) {
        BottomTab.HOME -> 0
        BottomTab.STATS -> 1
        BottomTab.CURRENCY -> 3
        BottomTab.PROFILE -> 4
        else -> -1
    }

    // 外层留出 16dp 左右浮动边距和 12dp 底部安全留白；导航本体固定 56dp 高
    val noGpuBlur = !GlassPerformance.blurEnabled
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .background(
                if (noGpuBlur) {
                    // 无实时模糊时，用底部白雾接住滚动内容，避免导航下方露出文字
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.30f),
                        0.45f to Color.White.copy(alpha = 0.84f),
                        1f to Color.White.copy(alpha = 0.99f)
                    )
                } else {
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
    ) {
        val shape = RoundedCornerShape(28.dp)
        BoxWithConstraints(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 12.dp)
                .height(56.dp)
                .shadow(
                    elevation = 12.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.06f),
                    spotColor = Color.Black.copy(alpha = 0.08f)
                )
                .clip(shape)
                // 半透明毛玻璃：底部图层已经对内容做了实时模糊，这里只叠加白色玻璃膜
                .background(
                    // 有 GPU 实时模糊时保留 0.55 的玻璃透感；无模糊能力时加厚白膜，避免下层文字穿透
                    if (GlassPerformance.blurEnabled) {
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = 0.30f),
                            1f to Color.White.copy(alpha = 0.38f)
                        )
                    } else {
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = 0.97f),
                            1f to Color.White.copy(alpha = 0.99f)
                        )
                    }
                )
                .border(1.dp, Color.White.copy(alpha = 0.72f), shape)
                .pointerInput(tabs, selected) {
                    val tracker = VelocityTracker()
                    detectHorizontalDragGestures(
                        onDragStart = { dragTotal = 0f; tracker.resetTracking() },
                        onHorizontalDrag = { change, amount ->
                            dragTotal += amount
                            tracker.addPosition(change.uptimeMillis, change.position)
                        },
                        onDragEnd = {
                            val velocity = tracker.calculateVelocity().x
                            if (abs(dragTotal) > size.width / 5f * 0.30f || abs(velocity) > 900f) {
                                val direction = when {
                                    abs(dragTotal) > 2f -> if (dragTotal > 0) 1 else -1
                                    velocity > 0 -> 1
                                    else -> -1
                                }
                                val next = (selectedIndex + direction).coerceIn(0, tabs.lastIndex)
                                if (next != selectedIndex) onSelect(tabs[next])
                            }
                        }
                    )
                }
        ) {
            // 指示器宽度和位置由容器实测宽度计算，不写死像素
            val slotWidth = maxWidth / 5
            val indicatorWidth = minOf(56.dp, slotWidth - 8.dp)
            val targetX = if (visualIndex >= 0) {
                slotWidth * visualIndex + (slotWidth - indicatorWidth) / 2
            } else 0.dp
            val indicatorX by animateDpAsState(
                targetValue = targetX,
                animationSpec = tween(
                    durationMillis = 300,
                    easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
                ),
                label = "tabIndicatorX"
            )
            if (visualIndex >= 0) {
                Box(
                    modifier = Modifier
                        .offset(x = indicatorX, y = 2.dp)
                        .width(indicatorWidth)
                        .height(52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color.White.copy(alpha = 0.70f))
                        .border(1.dp, Color.White.copy(alpha = 0.88f), RoundedCornerShape(26.dp))
                )
            }

            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                LiquidTabItem(tabs[0], selected == tabs[0], Modifier.weight(1f), selectedColor, idleColor, onSelect)
                LiquidTabItem(tabs[1], selected == tabs[1], Modifier.weight(1f), selectedColor, idleColor, onSelect)
                AddTabButton(Modifier.weight(1f).fillMaxHeight(), selectedColor, onAdd)
                LiquidTabItem(tabs[2], selected == tabs[2], Modifier.weight(1f), selectedColor, idleColor, onSelect)
                LiquidTabItem(tabs[3], selected == tabs[3], Modifier.weight(1f), selectedColor, idleColor, onSelect)
            }
        }
    }
}

@Composable
private fun AddTabButton(
    modifier: Modifier = Modifier,
    tint: Color,
    onAdd: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "addPressScale"
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = 12.dp,
                    shape = CircleShape,
                    ambientColor = tint.copy(alpha = 0.24f),
                    spotColor = tint.copy(alpha = 0.30f)
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(tint, Color(0xFF2A7CFF))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.72f), CircleShape)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onAdd
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = "记账",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun LiquidTabItem(
    tab: BottomTab,
    active: Boolean,
    modifier: Modifier = Modifier,
    selectedColor: Color,
    idleColor: Color,
    onSelect: (BottomTab) -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "tabPressScale"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(26.dp))
            .clickable(
                interactionSource = interaction,
                indication = null
            ) { onSelect(tab) }
            .padding(vertical = 4.dp)
    ) {
        Box(modifier = Modifier.size(26.dp), contentAlignment = Alignment.Center) {
            Icon(
                tab.icon,
                contentDescription = tab.label,
                tint = if (active) selectedColor else idleColor,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            tab.label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = if (active) selectedColor else idleColor,
            maxLines = 1
        )
    }
}

/** 首页右下角悬浮加号，唯一记账入口 */
@Composable
fun AddFab(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .size(58.dp)
            .shadow(14.dp, CircleShape, ambientColor = Navy.copy(alpha = 0.22f), spotColor = Navy.copy(alpha = 0.26f))
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(Color.White, Color(0xFFF3F6FA))
                )
            )
            .border(1.dp, Color.White, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "记账",
            tint = Navy,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
private fun GlassTabItem(
    tab: BottomTab,
    active: Boolean,
    modifier: Modifier = Modifier,
    onSelect: (BottomTab) -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onSelect(tab) }
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 42.dp, height = 26.dp)
                .clip(CircleShape)
                .background(if (active) Navy else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                tab.icon,
                contentDescription = tab.label,
                tint = if (active) Color.White else Slate,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            tab.label,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = if (active) Color(0xFF1A1A1A) else Color(0xFF8C8C8C)
        )
    }
}


/** 顶部全局磨砂玻璃：内容向顶部滚动时渐显，让下方内容透出柔和的雾面效果 */
@Composable
fun GlassHeaderScrim(
    scrolled: Boolean,
    content: @Composable () -> Unit
) {
    val active by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (scrolled) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(240),
        label = "glassHeader"
    )
    Box(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = active }
                .background(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.78f),
                        0.55f to Color.White.copy(alpha = 0.62f),
                        0.82f to Color(0xFFF7F9FD).copy(alpha = 0.34f),
                        1f to Color.White.copy(alpha = 0f)
                    )
                )
        )
        // 顶部柔光与底部分隔线，模拟液态玻璃边缘
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = active }
                .background(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.30f),
                        0.35f to Color.Transparent
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(1.dp)
                .graphicsLayer { alpha = active * 0.55f }
                .background(LineGray.copy(alpha = 0.6f))
        )
        content()
    }
}


/**
 * 全局液态玻璃：把滚动内容录制到图层，在顶部/底部边缘做真实高斯模糊，
 * 再叠加半透明玻璃和标题/导航，内容穿过时呈现透亮磨砂效果。
 */
@Composable
fun LiquidGlassLayer(
    contentLayer: GraphicsLayer,
    topActive: Boolean,
    topHeight: Dp,
    bottomHeight: Dp,
    topContent: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
    bottomContent: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
    topBlurRadius: Dp = 24.dp
) {
    val density = LocalDensity.current
    val radius = with(density) { topBlurRadius.toPx() }
    val blurEnabled = GlassPerformance.blurEnabled
    val blurLayer = rememberGraphicsLayer()
    if (blurEnabled) {
        blurLayer.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
    }
    val topAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (topActive) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(240),
        label = "liquidTopAlpha"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                if (blurEnabled) {
                    blurLayer.record { drawLayer(contentLayer) }
                    val topPx = topHeight.toPx()
                    if (topAlpha > 0f) {
                        // 顶部主体区域：实打实的高斯模糊
                        val fadePx = 20.dp.toPx().coerceAtMost(topPx * 0.3f)
                        val solidBottom = (topPx - fadePx).coerceAtLeast(0f)
                        clipRect(right = size.width, bottom = solidBottom) {
                            blurLayer.alpha = topAlpha
                            drawLayer(blurLayer)
                        }
                        // 底部 16dp 羽化：模糊层从实心渐隐到透明，与下方锐利列表自然衔接
                        if (fadePx > 0f) {
                            val steps = 8
                            val slice = fadePx / steps
                            for (i in 0 until steps) {
                                clipRect(
                                    top = solidBottom + slice * i,
                                    bottom = solidBottom + slice * (i + 1)
                                ) {
                                    blurLayer.alpha = topAlpha * (1f - (i + 1f) / steps)
                                    drawLayer(blurLayer)
                                }
                            }
                        }
                        blurLayer.alpha = 1f
                    }
                    val bottomPx = bottomHeight.toPx()
                    val bottomTop = size.height - bottomPx
                    val bottomFade = 20.dp.toPx().coerceAtMost(bottomPx * 0.3f)
                    // 底部导航上方 20dp 羽化，避免一条生硬的分界线
                    if (bottomFade > 0f) {
                        val steps = 8
                        val slice = bottomFade / steps
                        for (i in 0 until steps) {
                            clipRect(
                                top = bottomTop + slice * i,
                                bottom = bottomTop + slice * (i + 1)
                            ) {
                                blurLayer.alpha = (i + 1f) / steps
                                drawLayer(blurLayer)
                            }
                        }
                    }
                    clipRect(top = bottomTop + bottomFade, bottom = size.height) {
                        blurLayer.alpha = 1f
                        drawLayer(blurLayer)
                    }
                }
                drawContent()
            }
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .height(topHeight)
        ) { topContent() }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) { bottomContent() }
    }
}
