package com.ledger.app.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams

/**
 * 打赏商品目录。
 *
 * 三个商品 ID 需要先在 Google Play Console → 你的应用 → 创收 → 商品 → 一次性商品 里创建，
 * 且必须是「消耗型 / 可重复购买」的一次性商品（购买后 App 会调用 consume，用户可再次购买同一档位）。
 */
object TipProducts {

    const val COFFEE = "tip_coffee"
    const val MEAL = "tip_meal"
    const val SUPER = "tip_super"

    val ALL = listOf(COFFEE, MEAL, SUPER)

    /** 未连上商店（或商品还没在 Play Console 创建）时的兜底价格文案 */
    val fallbackPrice = mapOf(
        COFFEE to "\$1.99",
        MEAL to "\$4.99",
        SUPER to "\$9.99"
    )

    val title = mapOf(
        COFFEE to "请喝杯咖啡",
        MEAL to "加个鸡腿 / 一顿简餐",
        SUPER to "超级支持"
    )

    val blurb = mapOf(
        COFFEE to "一杯咖啡的心意，让这个 App 继续干净、无广告",
        MEAL to "多一点点鼓励，帮我负担服务器和开发时间",
        SUPER to "给长期维护加一把火，谢谢有你"
    )
}

/** 界面用的商品信息：价格优先取商店返回的本地化文案 */
data class TipProduct(
    val id: String,
    val title: String,
    val blurb: String,
    val price: String,
    val available: Boolean
)

/**
 * Google Play Billing 封装：
 * - 连接后查询 3 个一次性商品详情（拿到真实本地化价格）；
 * - 发起购买，成功后立即 consume，保证可以重复打赏；
 * - 启动时把历史上已付款但未消耗的订单也消耗掉，避免下次同档位提示「已拥有」；
 * - 所有回调都在主线程，异常统一转成温和提示文案，不抛出到界面。
 */
class TipBilling(
    context: Context,
    private val onProducts: (List<TipProduct>) -> Unit,
    private val onPurchaseSuccess: (String) -> Unit,
    private val onCanceled: () -> Unit,
    private val onError: (String) -> Unit
) {

    private val appContext = context.applicationContext

    private var detailsCache: Map<String, ProductDetails> = emptyMap()

    var connected: Boolean = false
        private set

    private val purchasesListener = PurchasesUpdatedListener { result, purchases ->
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val list = purchases.orEmpty()
                if (list.isEmpty()) onCanceled() else handlePurchases(list)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> onCanceled()
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                // 上一次没来得及消耗：先清掉旧订单，让用户可以重新购买
                restoreAndConsume { onError("这笔打赏上次没有完成，已为你重置，请再试一次") }
            }
            else -> onError(friendly(result))
        }
    }

    private val client: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
        )
        .build()

    /** 连接商店；已连接时直接回调现有商品 */
    fun connect() {
        if (client.isReady) {
            connected = true
            if (detailsCache.isNotEmpty()) emitProducts()
            return
        }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    connected = true
                    queryProducts()
                    restoreAndConsume {}
                } else {
                    connected = false
                    // 没有 Play 商店（模拟器 / 大陆无 GMS 设备）属于正常情况，给兜底价格即可
                    onProducts(fallbackProducts())
                    onError(friendly(result))
                }
            }

            override fun onBillingServiceDisconnected() {
                connected = false
                detailsCache = emptyMap()
            }
        })
    }

    fun queryProducts() {
        val products = TipProducts.ALL.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        client.queryProductDetailsAsync(params) { result, list ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                onProducts(fallbackProducts())
                return@queryProductDetailsAsync
            }
            val found = list.orEmpty().filter { it.productId.isNotBlank() }
            detailsCache = found.associateBy { it.productId }
            if (detailsCache.isEmpty()) {
                // 商品还没在 Play Console 创建：先用兜底价格，买的时候会再提示
                onProducts(fallbackProducts())
            } else {
                emitProducts()
            }
        }
    }

    private fun emitProducts() {
        onProducts(TipProducts.ALL.map { id ->
            val details = detailsCache[id]
            TipProduct(
                id = id,
                title = TipProducts.title[id].orEmpty(),
                blurb = TipProducts.blurb[id].orEmpty(),
                price = details?.oneTimePurchaseOfferDetails?.formattedPrice
                    ?: TipProducts.fallbackPrice[id].orEmpty(),
                available = details != null
            )
        })
    }

    private fun fallbackProducts(): List<TipProduct> = TipProducts.ALL.map { id ->
        TipProduct(
            id = id,
            title = TipProducts.title[id].orEmpty(),
            blurb = TipProducts.blurb[id].orEmpty(),
            price = TipProducts.fallbackPrice[id].orEmpty(),
            available = false
        )
    }

    /** 拉起 Google Play 购买弹窗；失败（商店不可用等）时给出温和提示 */
    fun purchase(activity: Activity, productId: String) {
        val details = detailsCache[productId]
        if (details == null) {
            onError("还没连上 Google Play 商店，暂时不能付款。可以先点下面的「本地模拟打赏」体验流程")
            return
        }
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .build()
                )
            )
            .build()
        val result = runCatching { client.launchBillingFlow(activity, params) }
            .getOrElse { BillingResult.newBuilder().setResponseCode(BillingClient.BillingResponseCode.ERROR).build() }
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            onError(friendly(result))
        }
    }

    private fun handlePurchases(purchases: List<Purchase>) {
        purchases.forEach { purchase ->
            if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return@forEach
            consume(purchase) { productId -> onPurchaseSuccess(productId) }
        }
    }

    private fun consume(purchase: Purchase, onDone: (String) -> Unit) {
        val product = purchase.products.firstOrNull().orEmpty()
        val params = ConsumeParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
        client.consumeAsync(params) { result, _ ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                onDone(product)
            } else {
                // 消耗失败也把徽章点亮：用户确实付过钱，不能因为一次网络抖动就当作没支持
                onDone(product)
            }
        }
    }

    /** 把历史已付款未消耗的订单消耗掉（重装 / 上次中断），顺便点亮徽章 */
    private fun restoreAndConsume(onFinished: () -> Unit) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        client.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                onFinished()
                return@queryPurchasesAsync
            }
            val unhandled = purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
            if (unhandled.isEmpty()) {
                onFinished()
                return@queryPurchasesAsync
            }
            var remaining = unhandled.size
            unhandled.forEach { purchase ->
                consume(purchase) {
                    remaining--
                    if (remaining == 0) onFinished()
                }
            }
        }
    }

    fun endConnection() {
        runCatching { client.endConnection() }
    }

    private fun friendly(result: BillingResult): String = when (result.responseCode) {
        BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
        BillingClient.BillingResponseCode.SERVICE_DISCONNECTED ->
            "Google Play 商店暂时不可用，请检查网络后再试"
        BillingClient.BillingResponseCode.BILLING_UNAVAILABLE ->
            "当前设备不支持 Google Play 结算（可能需要安装 Play 商店）"
        BillingClient.BillingResponseCode.ITEM_UNAVAILABLE ->
            "这个打赏档位暂未上架，稍后再试"
        BillingClient.BillingResponseCode.NETWORK_ERROR ->
            "网络连接不稳定，打赏没有完成，也没有扣款"
        BillingClient.BillingResponseCode.FEATURE_NOT_SUPPORTED ->
            "当前商店版本不支持这个功能，请更新 Google Play 商店"
        else -> "打赏暂时没完成（${result.responseCode}）" +
            result.debugMessage.takeIf { it.isNotBlank() }?.let { "：$it" }.orEmpty()
    }
}
