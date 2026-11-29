package com.ledger.app.ui.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledger.app.ui.theme.Coral
import com.ledger.app.ui.theme.LedgerGlass
import com.ledger.app.ui.theme.Navy

/**
 * 轻拟态胶囊按钮。
 * 未按下：双向柔和阴影（左上白光 + 右下深色）形成微浮雕；
 * 按下：外阴影收拢，内部切换为凹陷内阴影，形成按压反馈；
 * 使用 Role.Button 语义，文字使用 Navy / 白色，保证对比度。
 */
@Composable
fun GlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = false,
    brandColor: Color = Coral,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(50)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "glassPress"
    )
    val textColor = if (primary) Color.White else Navy

    Box(
        modifier = modifier
            .clip(shape)
            .shadow(
                elevation = if (pressed) 3.dp else 12.dp,
                shape = shape,
                ambientColor = Color.White.copy(alpha = 0.38f),
                spotColor = if (primary) brandColor.copy(alpha = 0.30f) else LedgerGlass.shadowDeep
            )
            .background(
                if (primary) {
                    Brush.verticalGradient(listOf(brandColor, brandColor.copy(alpha = 0.86f)))
                } else {
                    Brush.verticalGradient(listOf(LedgerGlass.surfaceStrong, LedgerGlass.surfaceBottom))
                }
            )
            .drawWithContent {
                // 静态内侧高光 + 底部淡阴影，形成微浮雕
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.55f),
                            Color.Transparent,
                            LedgerGlass.shadowDark.copy(alpha = 0.18f)
                        )
                    ),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                    style = Stroke(width = 1.dp.toPx())
                )
                // 按压内阴影，越按越明显；松开后淡出
                if (press > 0.01f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                LedgerGlass.shadowDeep.copy(alpha = 0.22f * press),
                                Color.Transparent,
                                Color.White.copy(alpha = 0.45f * press)
                            )
                        ),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
                drawContent()
            }
            .border(
                1.dp,
                if (primary) Color.White.copy(alpha = 0.55f) else LedgerGlass.border,
                shape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
            Text(
                text = text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = textColor.copy(alpha = if (enabled) 1f else 0.5f)
            )
        }
    }
}
