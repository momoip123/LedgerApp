package com.ledger.app.data.model

private val isoCountries = java.util.Locale.getISOCountries().toSet()

private val flagOverrides = mapOf(
    "CNY" to "🇨🇳", "USD" to "🇺🇸", "EUR" to "🇪🇺", "JPY" to "🇯🇵", "GBP" to "🇬🇧",
    "HKD" to "🇭🇰", "KRW" to "🇰🇷", "TWD" to "🇹🇼", "SGD" to "🇸🇬", "AUD" to "🇦🇺",
    "CAD" to "🇨🇦", "THB" to "🇹🇭", "AED" to "🇦🇪", "ARS" to "🇦🇷", "INR" to "🇮🇳",
    "RUB" to "🇷🇺", "BRL" to "🇧🇷", "MXN" to "🇲🇽", "IDR" to "🇮🇩", "MYR" to "🇲🇾",
    "PHP" to "🇵🇭", "VND" to "🇻🇳", "NZD" to "🇳🇿", "CHF" to "🇨🇭", "SEK" to "🇸🇪",
    "NOK" to "🇳🇴", "DKK" to "🇩🇰", "PLN" to "🇵🇱", "TRY" to "🇹🇷", "ZAR" to "🇿🇦",
    "SAR" to "🇸🇦", "ILS" to "🇮🇱", "EGP" to "🇪🇬", "NGN" to "🇳🇬", "KES" to "🇰🇪",
    "PKR" to "🇵🇰", "BDT" to "🇧🇩", "LKR" to "🇱🇰", "NPR" to "🇳🇵", "MMK" to "🇲🇲",
    "KHR" to "🇰🇭", "LAK" to "🇱🇦", "MOP" to "🇲🇴", "BND" to "🇧🇳", "IQD" to "🇮🇶",
    "IRR" to "🇮🇷", "KWD" to "🇰🇼", "QAR" to "🇶🇦", "OMR" to "🇴🇲", "BHD" to "🇧🇭",
    "JOD" to "🇯🇴", "LBP" to "🇱🇧", "MAD" to "🇲🇦", "DZD" to "🇩🇿", "TND" to "🇹🇳",
    "UAH" to "🇺🇦", "CZK" to "🇨🇿", "HUF" to "🇭🇺", "RON" to "🇷🇴", "BGN" to "🇧🇬",
    "ISK" to "🇮🇸", "CLP" to "🇨🇱", "COP" to "🇨🇴", "PEN" to "🇵🇪", "UYU" to "🇺🇾"
)

/** 货币对应的国旗 emoji；未知代码用前两位字母拼出区域指示符。 */
fun flagOf(code: String): String {
    flagOverrides[code.uppercase()]?.let { return it }
    val upper = code.uppercase()
    if (upper.length < 2 || upper.take(2).any { it !in 'A'..'Z' }) return "¤"
    // 只有真实存在的国家/地区代码才拼国旗，避免出现白旗问号
    if (upper.take(2) !in isoCountries) return "¤"
    return buildString {
        upper.take(2).forEach { char -> appendCodePoint(0x1F1E6 + (char - 'A')) }
    }
}
