package com.ledger.app.ui.glass

import android.os.Build

/**
 * 毛玻璃性能策略：
 * - Android 12（API 31）起才使用硬件 RenderEffect 做背景模糊；
 * - 低内存 / 低端机 / 软件渲染测试环境自动降级为不透明浅灰表面；
 * - 任何降级都不影响内边距、圆角和点击逻辑，只替换“透明+模糊”这一层视觉。
 */
object GlassPerformance {
    private val isRobolectric: Boolean
        get() = Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            Build.MANUFACTURER.contains("unknown", ignoreCase = true)

    private val isLowRam: Boolean by lazy {
        Runtime.getRuntime().maxMemory() < 256L * 1024 * 1024
    }

    /** 是否允许使用模糊；低端 / 旧系统 / 软件渲染直接 false */
    val blurEnabled: Boolean by lazy {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !isLowRam && !isRobolectric
    }

    /** 降级用的不透明浅灰表面，保证文字对比度和性能 */
    val fallbackSurface: androidx.compose.ui.graphics.Color
        get() = androidx.compose.ui.graphics.Color(0xFFF0F3F7)
}
