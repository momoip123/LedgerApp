package com.ledger.app.ui.ads

import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration

/**
 * 广告位常量。上线前把两个 ID 换成自己 AdMob 账号里的：
 * - APP_ID 在 AndroidManifest.xml 的 meta-data 里
 * - BANNER_UNIT 在这里
 * 现在用的是 Google 官方测试 ID，任何账号都能正常出测试广告。
 */
object AdsConfig {
    const val BANNER_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    /** 调试时把自己的设备加入测试列表，避免误点真实广告 */
    val testDeviceIds = listOf<String>()
}

/** 欧盟/英国等地首次启动需要征求广告个性化同意；不弹窗也不影响基本使用 */
fun requestAdConsent(activity: android.app.Activity) {
    runCatching {
        val params = com.google.android.ump.ConsentRequestParameters.Builder().build()
        val info = com.google.android.ump.UserMessagingPlatform.getConsentInformation(activity)
        info.requestConsentInfoUpdate(
            activity,
            params,
            {
                com.google.android.ump.UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { }
            },
            { Log.w("LedgerAds", "consent update failed: ${it.message}") }
        )
    }.onFailure { Log.w("LedgerAds", "consent failed: ${it.message}") }
}

fun initAds(context: Context) {
    runCatching {
        MobileAds.initialize(context) { }
        val config = RequestConfiguration.Builder()
            .setTestDeviceIds(AdsConfig.testDeviceIds)
            .build()
        MobileAds.setRequestConfiguration(config)
    }.onFailure { Log.w("LedgerAds", "ads init failed: ${it.message}") }
}

/**
 * 底部横幅广告。visible 为 false（已开通 Pro）时完全不创建 AdView，
 * 不加载、也不占高度。
 */
@Composable
fun ProBannerAd(visible: Boolean, modifier: Modifier = Modifier) {
    if (!visible) return
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                AdView(ctx).apply {
                    setAdSize(AdSize.BANNER)
                    adUnitId = AdsConfig.BANNER_UNIT_ID
                    runCatching { loadAd(AdRequest.Builder().build()) }
                        .onFailure { Log.w("LedgerAds", "banner load failed: ${it.message}") }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
