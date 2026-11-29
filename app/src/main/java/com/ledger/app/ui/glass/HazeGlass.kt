package com.ledger.app.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect

/**
 * iOS 风格渐进式模糊：
 * 顶部从屏幕最上沿模糊最强（1f）向下平滑过渡到 0f；
 * 底部从屏幕最下沿最强（1f）向上过渡到 0f。
 */
@Composable
fun Modifier.hazeTopBar(hazeState: HazeState): Modifier = hazeEffect(hazeState) {
    blurRadius = 22.dp
    // 不要白色玻璃膜，只保留内容本身的渐进模糊
    backgroundColor = Color.Transparent
    tints = listOf(HazeTint(Color.Transparent))
    progressive = HazeProgressive.verticalGradient(startIntensity = 1f, endIntensity = 0f)
}

@Composable
fun Modifier.hazeBottomBar(hazeState: HazeState): Modifier = hazeEffect(hazeState) {
    blurRadius = 22.dp
    backgroundColor = Color.Transparent
    tints = listOf(HazeTint(Color.Transparent))
    progressive = HazeProgressive.verticalGradient(startIntensity = 0f, endIntensity = 1f)
}
