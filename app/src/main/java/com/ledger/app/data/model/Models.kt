package com.ledger.app.data.model

import com.ledger.app.ui.i18n.I18n

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class TransactionType(val label: String) {
    EXPENSE("支出"), INCOME("收入")
}

data class Category(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val background: Color,
    val subcategories: List<String> = emptyList()
)

private fun category(
    key: String,
    icon: ImageVector,
    tint: Color,
    background: Color,
    subs: List<String> = emptyList(),
    label: String = key
) = Category(key, label, icon, tint, background, subs)

val expenseCategories: List<Category> = listOf(
    category(
        "餐饮", Icons.Filled.Restaurant, Color(0xFFFF7A59), Color(0xFFFFF0EB),
        listOf("早餐", "午餐", "晚餐", "外卖", "零食饮料", "咖啡奶茶", "聚餐请客", "买菜食材")
    ),
    category(
        "居住", Icons.Filled.Home, Color(0xFFF5A623), Color(0xFFFFF7E6),
        listOf("房租", "房贷", "水电燃气", "物业费", "宽带网费", "家居维修", "家具家电")
    ),
    category(
        "交通", Icons.Filled.DirectionsCar, Color(0xFF2E9DFF), Color(0xFFEAF5FF),
        listOf("公交地铁", "打车网约车", "加油", "停车费", "车辆保养", "保险年检", "火车高铁", "飞机")
    ),
    category(
        "购物", Icons.Filled.ShoppingBag, Color(0xFF8B5CF6), Color(0xFFF1EBFF),
        listOf("服饰鞋包", "日用百货", "数码电器", "美妆护肤", "母婴用品", "宠物用品", "图书文具")
    ),
    category(
        "娱乐", Icons.Filled.SportsEsports, Color(0xFFE85AA0), Color(0xFFFFE9F3),
        listOf("电影演出", "游戏充值", "会员订阅", "运动健身", "旅游度假", "酒吧KTV")
    ),
    category(
        "医疗健康", Icons.Filled.MedicalServices, Color(0xFFFF6B6B), Color(0xFFFFECEC),
        listOf("挂号问诊", "药品", "体检", "住院手术", "牙科眼科", "保健品")
    ),
    category(
        "教育学习", Icons.Filled.School, Color(0xFF5B8DEF), Color(0xFFEDF3FF),
        listOf("学费", "培训课程", "书籍资料", "考试报名", "学习工具")
    ),
    category(
        "人情往来", Icons.Filled.CardGiftcard, Color(0xFFE05B7A), Color(0xFFFFEDF2),
        listOf("红包礼金", "礼物", "请客送礼", "婚丧嫁娶")
    ),
    category(
        "通讯", Icons.Filled.Call, Color(0xFF14B8A6), Color(0xFFE6FAF7),
        listOf("手机话费", "流量套餐", "快递费")
    ),
    category(
        "金融保险", Icons.Filled.AccountBalance, Color(0xFF7C6CF2), Color(0xFFF0EDFF),
        listOf("保险费", "手续费", "利息支出", "投资亏损")
    ),
    category(
        "其他支出", Icons.Filled.MoreHoriz, Color(0xFF8A94A6), Color(0xFFF1F3F5),
        listOf("意外损失", "捐赠", "罚款", "未分类")
    )
)

val incomeCategories: List<Category> = listOf(
    category(
        "职业收入", Icons.Filled.Work, Color(0xFF2ED3A3), Color(0xFFE6FAF3),
        listOf("工资", "奖金", "年终奖", "加班费", "补贴津贴")
    ),
    category(
        "理财收入", Icons.Filled.TrendingUp, Color(0xFF2E9DFF), Color(0xFFEAF5FF),
        listOf("利息", "基金收益", "股票收益", "分红", "房租收入")
    ),
    category(
        "副业收入", Icons.Filled.Storefront, Color(0xFF8B5CF6), Color(0xFFF1EBFF),
        listOf("兼职", "稿费", "直播/自媒体", "二手闲置出售")
    ),
    category(
        "其他收入", Icons.Filled.AddCircle, Color(0xFFF5A623), Color(0xFFFFF7E6),
        listOf("红包", "报销", "退款", "意外之财", "未分类")
    )
)

fun categoriesFor(type: TransactionType): List<Category> =
    if (type == TransactionType.INCOME) incomeCategories else expenseCategories

val allCategories: List<Category> = expenseCategories + incomeCategories

fun categoryOf(key: String): Category {
    val primary = key.substringBefore(" · ")
    val alias = when (primary) {
        "住房" -> "居住"
        "收入" -> "其他收入"
        else -> primary
    }
    return allCategories.firstOrNull { it.key == alias || it.label == alias }
        ?: expenseCategories.last()
}

fun categoryTypeOf(key: String): TransactionType {
    val primary = key.substringBefore(" · ")
    return if (incomeCategories.any { it.key == primary || it.label == primary }) {
        TransactionType.INCOME
    } else TransactionType.EXPENSE
}

data class CurrencyInfo(
    val code: String,
    val symbol: String,
    val name: String,
    /** 1 单位该货币 = 多少 CNY */
    val cnyPerUnit: Double,
    val isCustom: Boolean = false
)

data class CurrencyDef(val code: String, val symbol: String, val name: String, val cnyPerUnit: Double)

private fun c(code: String, symbol: String, name: String, cnyPerUnit: Double) =
    CurrencyDef(code, symbol, name, cnyPerUnit)

/** 全球常用国际货币，1 单位 = ? CNY（离线兜底，联网后由汇率接口刷新） */
val globalCurrencies: List<CurrencyDef> = listOf(
    c("CNY", "¥", "人民币", 1.0),
    c("USD", "\$", "美元", 7.25),
    c("EUR", "€", "欧元", 7.88),
    c("JPY", "¥", "日元", 0.0485),
    c("GBP", "£", "英镑", 9.25),
    c("HKD", "HK\$", "港币", 0.935),
    c("MOP", "MOP\$", "澳门元", 0.906),
    c("TWD", "NT\$", "新台币", 0.224),
    c("KRW", "₩", "韩元", 0.0053),
    c("SGD", "S\$", "新加坡元", 5.40),
    c("AUD", "A\$", "澳大利亚元", 4.72),
    c("NZD", "NZ\$", "新西兰元", 4.28),
    c("CAD", "C\$", "加拿大元", 5.22),
    c("CHF", "Fr", "瑞士法郎", 8.12),
    c("SEK", "kr", "瑞典克朗", 0.68),
    c("NOK", "kr", "挪威克朗", 0.67),
    c("DKK", "kr", "丹麦克朗", 1.056),
    c("ISK", "kr", "冰岛克朗", 0.052),
    c("RUB", "₽", "俄罗斯卢布", 0.078),
    c("UAH", "₴", "乌克兰格里夫纳", 0.174),
    c("PLN", "zł", "波兰兹罗提", 1.80),
    c("CZK", "Kč", "捷克克朗", 0.31),
    c("HUF", "Ft", "匈牙利福林", 0.020),
    c("RON", "lei", "罗马尼亚列伊", 1.57),
    c("BGN", "лв", "保加利亚列弗", 4.03),
    c("RSD", "дин", "塞尔维亚第纳尔", 0.067),
    c("BAM", "KM", "波黑可兑换马克", 4.03),
    c("MKD", "ден", "北马其顿第纳尔", 0.126),
    c("ALL", "L", "阿尔巴尼亚列克", 0.078),
    c("MDL", "L", "摩尔多瓦列伊", 0.40),
    c("BYN", "Br", "白俄罗斯卢布", 2.20),
    c("TRY", "₺", "土耳其里拉", 0.21),
    c("ILS", "₪", "以色列新谢克尔", 1.94),
    c("AED", "د.إ", "阿联酋迪拉姆", 1.97),
    c("SAR", "SR", "沙特里亚尔", 1.93),
    c("QAR", "QR", "卡塔尔里亚尔", 1.99),
    c("KWD", "KD", "科威特第纳尔", 23.6),
    c("BHD", "BD", "巴林第纳尔", 19.2),
    c("OMR", "RO", "阿曼里亚尔", 18.8),
    c("JOD", "JD", "约旦第纳尔", 10.2),
    c("LBP", "L£", "黎巴嫩镑", 0.000081),
    c("IQD", "ID", "伊拉克第纳尔", 0.0055),
    c("IRR", "IRR", "伊朗里亚尔", 0.00017),
    c("YER", "YER", "也门里亚尔", 0.029),
    c("EGP", "E£", "埃及镑", 0.15),
    c("ZAR", "R", "南非兰特", 0.40),
    c("NGN", "₦", "尼日利亚奈拉", 0.0047),
    c("KES", "KSh", "肯尼亚先令", 0.056),
    c("GHS", "₵", "加纳塞地", 0.48),
    c("MAD", "DH", "摩洛哥迪拉姆", 0.73),
    c("DZD", "DA", "阿尔及利亚第纳尔", 0.054),
    c("TND", "DT", "突尼斯第纳尔", 2.35),
    c("ETB", "Br", "埃塞俄比亚比尔", 0.055),
    c("TZS", "TSh", "坦桑尼亚先令", 0.0028),
    c("UGX", "USh", "乌干达先令", 0.0019),
    c("ZMW", "ZK", "赞比亚克瓦查", 0.27),
    c("MZN", "MT", "莫桑比克梅蒂卡尔", 0.11),
    c("MUR", "₨", "毛里求斯卢比", 0.16),
    c("SCR", "₨", "塞舌尔卢比", 0.50),
    c("MGA", "Ar", "马达加斯加阿里亚里", 0.0016),
    c("MWK", "MK", "马拉维克瓦查", 0.0042),
    c("BWP", "P", "博茨瓦纳普拉", 0.53),
    c("LSL", "L", "莱索托洛蒂", 0.40),
    c("SZL", "E", "斯威士兰里兰吉尼", 0.40),
    c("NAD", "N\$", "纳米比亚元", 0.40),
    c("GMD", "D", "冈比亚达拉西", 0.10),
    c("GNF", "FG", "几内亚法郎", 0.00084),
    c("SLL", "Le", "塞拉利昂利昂", 0.0005),
    c("LRD", "L\$", "利比里亚元", 0.037),
    c("CVE", "Esc", "佛得角埃斯库多", 0.071),
    c("STN", "Db", "圣多美多布拉", 0.33),
    c("KMF", "CF", "科摩罗法郎", 0.012),
    c("AOA", "Kz", "安哥拉宽扎", 0.008),
    c("CDF", "FC", "刚果法郎", 0.0026),
    c("RWF", "FRw", "卢旺达法郎", 0.0058),
    c("BIF", "FBu", "布隆迪法郎", 0.0025),
    c("DJF", "Fdj", "吉布提法郎", 0.041),
    c("SOS", "Sh", "索马里先令", 0.0127),
    c("SDG", "SDG", "苏丹镑", 0.012),
    c("LYD", "LD", "利比亚第纳尔", 1.50),
    c("INR", "₹", "印度卢比", 0.087),
    c("PKR", "₨", "巴基斯坦卢比", 0.026),
    c("BDT", "৳", "孟加拉塔卡", 0.060),
    c("LKR", "Rs", "斯里兰卡卢比", 0.024),
    c("NPR", "₨", "尼泊尔卢比", 0.054),
    c("MVR", "Rf", "马尔代夫拉菲亚", 0.47),
    c("MMK", "K", "缅甸缅元", 0.0035),
    c("THB", "฿", "泰铢", 0.205),
    c("VND", "₫", "越南盾", 0.000285),
    c("LAK", "₭", "老挝基普", 0.00033),
    c("KHR", "៛", "柬埔寨瑞尔", 0.0018),
    c("MYR", "RM", "马来西亚林吉特", 1.62),
    c("IDR", "Rp", "印尼盾", 0.00045),
    c("PHP", "₱", "菲律宾比索", 0.125),
    c("BND", "B\$", "文莱元", 5.40),
    c("MNT", "₮", "蒙古图格里克", 0.0021),
    c("KZT", "₸", "哈萨克斯坦坚戈", 0.014),
    c("UZS", "so'm", "乌兹别克斯坦苏姆", 0.00057),
    c("KGS", "с", "吉尔吉斯斯坦索姆", 0.083),
    c("TJS", "SM", "塔吉克斯坦索莫尼", 0.67),
    c("TMT", "T", "土库曼斯坦马纳特", 2.07),
    c("AZN", "₼", "阿塞拜疆马纳特", 4.26),
    c("GEL", "₾", "格鲁吉亚拉里", 2.60),
    c("AMD", "֏", "亚美尼亚德拉姆", 0.0187),
    c("AFN", "؋", "阿富汗尼", 0.103),
    c("BRL", "R\$", "巴西雷亚尔", 1.30),
    c("ARS", "AR\$", "阿根廷比索", 0.006),
    c("CLP", "CLP\$", "智利比索", 0.0076),
    c("COP", "COL\$", "哥伦比亚比索", 0.0018),
    c("PEN", "S/", "秘鲁索尔", 1.95),
    c("UYU", "\$U", "乌拉圭比索", 0.18),
    c("VES", "Bs", "委内瑞拉玻利瓦尔", 0.0075),
    c("MXN", "Mex\$", "墨西哥比索", 0.38),
    c("GTQ", "Q", "危地马拉格查尔", 0.94),
    c("CRC", "₡", "哥斯达黎加科朗", 0.014),
    c("DOP", "RD\$", "多米尼加比索", 0.12),
    c("JMD", "J\$", "牙买加元", 0.046),
    c("TTD", "TT\$", "特立尼达和多巴哥元", 1.07),
    c("BSD", "B\$", "巴哈马元", 7.25),
    c("BBD", "Bds\$", "巴巴多斯元", 3.63),
    c("XCD", "EC\$", "东加勒比元", 2.68),
    c("KYD", "CI\$", "开曼群岛元", 8.70),
    c("BMD", "BD\$", "百慕大元", 7.25),
    c("ANG", "ƒ", "荷属安的列斯盾", 4.05),
    c("AWG", "ƒ", "阿鲁巴弗罗林", 4.05),
    c("PAB", "B/.", "巴拿马巴波亚", 7.25),
    c("NIO", "C\$", "尼加拉瓜科多巴", 0.20),
    c("HNL", "L", "洪都拉斯伦皮拉", 0.29),
    c("HTG", "G", "海地古德", 0.055),
    c("CUP", "CUP\$", "古巴比索", 0.30),
    c("SRD", "Sr\$", "苏里南元", 0.20),
    c("GYD", "GY\$", "圭亚那元", 0.036),
    c("BZD", "BZ\$", "伯利兹元", 3.60),
    c("FJD", "FJ\$", "斐济元", 3.24),
    c("PGK", "K", "巴布亚新几内亚基那", 1.85),
    c("SBD", "SI\$", "所罗门群岛元", 0.87),
    c("VUV", "VT", "瓦努阿图瓦图", 0.061),
    c("WST", "WS\$", "萨摩亚塔拉", 2.65),
    c("TOP", "T\$", "汤加潘加", 3.05),
    c("XPF", "₣", "太平洋法郎", 0.066),
    c("XAF", "FCFA", "中非法郎", 0.012),
    c("XOF", "CFA", "西非法郎", 0.012)
)

val commonCurrencyCodes: List<String> =
    listOf("CNY", "USD", "EUR", "JPY", "GBP", "HKD", "TWD", "KRW", "SGD", "AUD", "CAD", "THB")

/** 1 CNY 可兑换的外币数量 */
val fallbackRates: Map<String, Double> = globalCurrencies.associate { it.code to (1.0 / it.cnyPerUnit) }

val currencyNames: Map<String, Pair<String, String>> =
    globalCurrencies.associate { it.code to (it.symbol to it.name) }

fun symbolOf(code: String, custom: List<CurrencyInfo> = emptyList()): String =
    custom.firstOrNull { it.code == code }?.symbol ?: currencyNames[code]?.first ?: code

fun nameOf(code: String, custom: List<CurrencyInfo> = emptyList()): String {
    val fallback = custom.firstOrNull { it.code == code }?.name ?: currencyNames[code]?.second ?: code
    return I18n.currencyName(code, fallback)
}

/** 金额格式化：始终保留两位小数并加千分位 */
fun formatAmount(cents: Long, prependSymbol: Boolean = true, symbol: String = "¥"): String {
    val value = cents / 100.0
    val text = String.format(Locale.CHINA, "%,.2f", value)
    return if (prependSymbol) "$symbol$text" else text
}

fun formatSigned(cents: Long, type: TransactionType, symbol: String = "¥"): String {
    val sign = if (type == TransactionType.EXPENSE) "-" else "+"
    return "$sign${formatAmount(cents, true, symbol)}"
}

/** 账单 PDF 只有日期、没有交易时间时，时间部分会是 0 点：这类记录不显示 "00:00"，避免看起来像日期是 0 */
fun hasTimeOfDay(epochMillis: Long): Boolean {
    val c = Calendar.getInstance().apply { timeInMillis = epochMillis }
    return c.get(Calendar.HOUR_OF_DAY) != 0 || c.get(Calendar.MINUTE) != 0 || c.get(Calendar.SECOND) != 0
}

fun formatDateTime(epochMillis: Long): String {
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = epochMillis }
    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val isYesterday = yesterday.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        yesterday.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    val hm = SimpleDateFormat("HH:mm", Locale.CHINA).format(Date(epochMillis))
    return when {
        sameDay -> "今天 $hm"
        isYesterday -> "昨天 $hm"
        else -> SimpleDateFormat("MM月dd日", Locale.CHINA).format(Date(epochMillis))
    }
}

fun monthRange(offset: Int = 0): Pair<Long, Long> {
    val cal = Calendar.getInstance()
    cal.add(Calendar.MONTH, offset)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val start = cal.timeInMillis
    cal.add(Calendar.MONTH, 1)
    return start to cal.timeInMillis
}
