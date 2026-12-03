package com.ledger.app.data.repository

import com.ledger.app.data.local.CurrencyDao
import com.ledger.app.data.local.CustomCurrencyEntity
import com.ledger.app.data.model.CurrencyInfo
import com.ledger.app.data.model.fallbackRates
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.ledger.app.data.model.RateApiEndpoint
import com.ledger.app.data.model.currencyNames
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class RateState(
    val rates: Map<String, Double> = emptyMap(),
    val updatedAt: Long = 0L,
    val online: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null
)

class CurrencyRepository(
    private val dao: CurrencyDao,
    private val settings: com.ledger.app.data.settings.SettingsRepository
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val _state = MutableStateFlow(RateState())
    private val refreshMutex = Mutex()

    /** 清空数据时递增，阻止仍在进行中的网络请求把汇率重新写回来。 */
    @Volatile
    private var generation = 0

    val state: StateFlow<RateState> = _state.asStateFlow()

    /** 自定义货币，统一折算成「1 单位 = ? CNY」 */
    val customCurrencies: Flow<List<CurrencyInfo>> = dao.observeAll().map { list ->
        list.map {
            CurrencyInfo(
                code = it.code,
                symbol = it.symbol,
                name = it.name,
                cnyPerUnit = it.cnyPerUnit,
                isCustom = true
            )
        }
    }

    suspend fun restoreCache() {
        val currentGeneration = generation
        if (settings.rateApis.first().isEmpty()) return
        val cached = settings.cachedRates()
        if (currentGeneration != generation) return
        if (!cached.isNullOrEmpty()) {
            _state.value = _state.value.copy(
                rates = cached,
                updatedAt = settings.ratesUpdatedAt(),
                online = false,
                error = "离线缓存"
            )
        }
    }

    suspend fun refresh() {
        refreshMutex.withLock { doRefresh() }
    }

    private suspend fun doRefresh() {
        val currentGeneration = generation
        val allApis = settings.rateApis.first().filter { it.url.isNotBlank() }
        if (currentGeneration != generation) return
        val endpoints = allApis.filter { it.enabled }
        if (endpoints.isEmpty()) {
            // 接口临时关闭不等于汇率失效：优先保留内存中已有汇率，其次回读离线缓存。
            val cached = settings.cachedRates()
            if (currentGeneration != generation) return
            val keptRates = _state.value.rates.ifEmpty { cached.orEmpty() }
            _state.value = _state.value.copy(
                rates = keptRates,
                loading = false,
                online = false,
                error = if (allApis.isEmpty()) "未配置汇率 API" else "未启用汇率接口",
                updatedAt = if (keptRates.isNotEmpty()) settings.ratesUpdatedAt() else 0L
            )
            return
        }

        _state.value = _state.value.copy(loading = true, error = null)
        var lastError: String? = null
        for (endpoint in endpoints) {
            val result = withContext(Dispatchers.IO) {
                runCatching { fetchRates(endpoint.url, endpoint.key) }
            }
            result.onSuccess { rates ->
                if (currentGeneration != generation) return
                _state.value = RateState(
                    rates = rates,
                    updatedAt = System.currentTimeMillis(),
                    online = true,
                    loading = false
                )
                settings.saveCachedRates(rates, _state.value.updatedAt)
                return
            }.onFailure { error ->
                lastError = error.message ?: "网络不可用"
            }
        }
        if (currentGeneration != generation) return
        _state.value = _state.value.copy(
            loading = false,
            online = false,
            error = lastError ?: "所有接口均不可用"
        )
    }

    /** 清空自定义货币和内存/离线汇率状态。 */
    suspend fun clearAll() {
        generation++
        dao.clearAll()
        _state.value = RateState()
    }

    /** 测速：实际请求并解析一次，返回耗时（毫秒）。 */
    suspend fun testApi(endpoint: RateApiEndpoint): Result<Long> = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        runCatching {
            fetchRates(endpoint.url, endpoint.key)
            System.currentTimeMillis() - started
        }
    }

    private fun fetchRates(url: String, key: String): Map<String, Double> {
        val normalizedUrl = url.trim().let {
            if (it.contains("api.frankfurter.dev") && it.contains("openapi.json")) {
                "https://api.frankfurter.dev/v2/rates?base=CNY"
            } else it
        }
        val requestUrl = normalizedUrl
            .replace("{base}", "CNY")
            .replace("{key}", if (key.isBlank()) "" else URLEncoder.encode(key, "UTF-8"))
        val builder = Request.Builder().url(requestUrl).get()
        if (key.isNotBlank()) {
            builder.header("Authorization", "Bearer $key")
            builder.header("X-API-Key", key)
        }
        return client.newCall(builder.build()).execute().use { response ->
            require(response.isSuccessful) { "HTTP ${response.code}" }
            val body = response.body?.string().orEmpty()
            parseRates(body)
        }
    }

    /**
     * 兼容常见汇率接口：
     * 1) { "base": "CNY", "rates": { "USD": 0.14 } }
     * 2) { "base_code": "CNY", "conversion_rates": { ... } }
     * 3) { "data": { "base": "CNY", "rates": { ... } } }
     * 返回值统一成「1 CNY = X 目标币」的 rates，进而换算成「1 目标币 = ? CNY」。
     */
    internal fun parseRatesForTest(body: String): Map<String, Double> = parseRates(body)

    private fun parseRates(body: String): Map<String, Double> {
        val trimmed = body.trim()
        if (trimmed.startsWith("[")) return parseFrankfurterV2(trimmed)
        val root = JSONObject(body)
        require(root.optString("result", "success") == "success") {
            root.optString("error-type").ifBlank { "接口返回失败" }
        }
        val data = root.optJSONObject("data")
        val ratesObj = root.optJSONObject("rates")
            ?: root.optJSONObject("conversion_rates")
            ?: data?.optJSONObject("rates")
            ?: data?.optJSONObject("conversion_rates")
            ?: throw IllegalArgumentException("接口没有 rates 字段")
        val base = listOf(
            root.optString("base_code"),
            root.optString("base"),
            data?.optString("base_code").orEmpty(),
            data?.optString("base").orEmpty(),
            "CNY"
        ).firstOrNull { it.isNotBlank() }!!.uppercase()

        val raw = buildMap {
            val keys = ratesObj.keys()
            while (keys.hasNext()) {
                val rawCode = keys.next()
                val code = rawCode.uppercase()
                val value = when (val v = ratesObj.opt(rawCode)) {
                    is Number -> v.toDouble()
                    is String -> v.toDoubleOrNull()
                    else -> null
                }
                if (value != null && value > 0.0) put(code, value)
            }
        }
        require(raw.isNotEmpty()) { "接口没有可用汇率" }
        return normalizeRateMap(raw, base)
    }

    private fun normalizeRateMap(raw: Map<String, Double>, base: String): Map<String, Double> {
        val cnyPerBase = if (base == "CNY") 1.0 else raw["CNY"]
            ?: throw IllegalArgumentException("接口未返回 CNY 汇率，无法换算")
        return buildMap {
            put("CNY", 1.0)
            currencyNames.keys.forEach { code ->
                if (code != "CNY") {
                    raw[code]?.let { rate ->
                        put(code, if (base == "CNY") rate else rate / cnyPerBase)
                    }
                }
            }
        }
    }

    /**
     * Frankfurter v2 /rates 返回 JSON 数组：
     * [{"date":"2026-11-30","base":"CNY","quote":"AED","rate":0.55208}, ...]
     * 同一接口可能同时包含多个基准币种，这里选择带 CNY 的那组，统一成 1 CNY = X 目标币。
     */
    private fun parseFrankfurterV2(body: String): Map<String, Double> {
        val rows = JSONArray(body)
        require(rows.length() > 0) { "接口没有可用汇率" }
        val parsed = buildList {
            for (i in 0 until rows.length()) {
                val obj = rows.optJSONObject(i) ?: continue
                val base = obj.optString("base").uppercase()
                val quote = obj.optString("quote").uppercase()
                val rate = obj.optDouble("rate", Double.NaN)
                if (base.isBlank() || quote.isBlank() || rate.isNaN() || rate <= 0.0) continue
                add(base to (quote to rate))
            }
        }
        require(parsed.isNotEmpty()) { "接口没有可用汇率" }
        val base = parsed.firstOrNull { it.first == "CNY" }?.first
            ?: parsed.first().first
        val raw = buildMap {
            parsed.filter { it.first == base }.forEach { (_, pair) ->
                val (quote, rate) = pair
                if (quote != base) put(quote, rate)
            }
        }
        require(raw.isNotEmpty()) { "接口没有可用汇率" }
        return normalizeRateMap(raw, base)
    }

    suspend fun addCustom(code: String, symbol: String, name: String, cnyPerUnit: Double) {
        dao.upsert(
            CustomCurrencyEntity(
                code = code.trim().uppercase(),
                symbol = symbol.ifBlank { code.trim().uppercase() },
                name = name.ifBlank { code.trim().uppercase() },
                cnyPerUnit = cnyPerUnit
            )
        )
    }

    suspend fun removeCustom(code: String) = dao.delete(code)

    fun cnyPerUnit(code: String, custom: List<CurrencyInfo>): Double {
        if (code == "CNY") return 1.0
        val apiRate = _state.value.rates[code]
        if (apiRate != null && apiRate > 0.0) return 1.0 / apiRate
        custom.firstOrNull { it.code == code }?.let { return it.cnyPerUnit }
        // 没有实时/自定义汇率时，用内置参考汇率兜底，保证汇率页与新增页口径一致。
        fallbackRates[code]?.takeIf { it > 0.0 }?.let { return 1.0 / it }
        return 0.0
    }

    fun symbolFor(code: String, custom: List<CurrencyInfo>): String =
        custom.firstOrNull { it.code == code }?.symbol ?: currencyNames[code]?.first ?: code
}
