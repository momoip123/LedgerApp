package com.ledger.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "transactions", indices = [Index(value = ["occurredAt"])])
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val note: String = "",
    /** 原币种金额，单位为分（日元等零小数货币也统一按分存储） */
    val amountMinor: Long,
    val currency: String,
    /** 记账当时的汇率：1 单位原币 = 多少 CNY */
    val cnyPerUnit: Double,
    /** 折算后的人民币分，统计统一用它 */
    val cnyCents: Long,
    val type: String,
    val category: String,
    val occurredAt: Long,
    /** 是否以双币种方式记账（同时保存第二币种金额） */
    val dualCurrency: Boolean = false,
    /** 第二币种代码，仅双币种账目使用；旧数据可能为空 */
    val quoteCurrency: String = "",
    /** 第二币种金额，单位为分 */
    val quoteAmountMinor: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_currencies")
data class CustomCurrencyEntity(
    @PrimaryKey val code: String,
    val symbol: String,
    val name: String,
    /** 1 单位该货币 = 多少 CNY */
    val cnyPerUnit: Double
)
