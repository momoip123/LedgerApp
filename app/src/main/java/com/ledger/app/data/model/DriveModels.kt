package com.ledger.app.data.model

import org.json.JSONObject

/**
 * 免费导出额度（保存在 Drive appDataFolder 的 export_quota.json）。
 * 预留 isPro 字段，后续接内购时只需改写它即可解锁不限次数。
 */
data class ExportQuota(
    val limit: Int = DEFAULT_LIMIT,
    val used: Int = 0,
    val isPro: Boolean = false,
    val updatedAt: Long = 0L
) {
    val remaining: Int get() = (limit - used).coerceAtLeast(0)
    val blocked: Boolean get() = !isPro && used >= limit

    fun toJson(): String = JSONObject().apply {
        put("limit", limit)
        put("used", used)
        put("isPro", isPro)
        put("updatedAt", System.currentTimeMillis())
    }.toString()

    companion object {
        const val DEFAULT_LIMIT = 5
        const val FILE_NAME = "export_quota.json"

        fun fromJson(raw: String?): ExportQuota {
            if (raw.isNullOrBlank()) return ExportQuota()
            return runCatching {
                val json = JSONObject(raw)
                ExportQuota(
                    limit = json.optInt("limit", DEFAULT_LIMIT).coerceAtLeast(0),
                    used = json.optInt("used", 0).coerceAtLeast(0),
                    isPro = json.optBoolean("isPro", false),
                    updatedAt = json.optLong("updatedAt", 0L)
                )
            }.getOrDefault(ExportQuota())
        }
    }
}
