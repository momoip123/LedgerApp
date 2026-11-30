package com.ledger.app.data.model

/** 一个可配置的汇率接口；多个接口按列表顺序依次尝试。 */
data class RateApiEndpoint(
    val id: String,
    val name: String,
    val url: String,
    val key: String = ""
) {
    val displayName: String get() = name.ifBlank { url.substringAfter("://").substringBefore("/") }
}
