package com.ledger.app.data.model

/** 一个可配置的汇率接口；多个接口按列表顺序依次尝试。 */
data class RateApiEndpoint(
    val id: String,
    val name: String,
    val url: String,
    val key: String = "",
    /** 当前启用；同一时间只允许一个接口启用。 */
    val enabled: Boolean = false
) {
    val displayName: String get() = name.ifBlank { url.substringAfter("://").substringBefore("/") }
}
