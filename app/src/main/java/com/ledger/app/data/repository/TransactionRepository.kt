package com.ledger.app.data.repository

import com.ledger.app.data.local.TransactionDao
import com.ledger.app.data.local.TransactionEntity
import com.ledger.app.data.model.TransactionType
import kotlinx.coroutines.flow.Flow

class TransactionRepository(private val dao: TransactionDao) {

    val transactions: Flow<List<TransactionEntity>> = dao.observeAll()

    suspend fun add(
        title: String,
        note: String,
        amountMinor: Long,
        currency: String,
        cnyPerUnit: Double,
        type: TransactionType,
        category: String,
        occurredAt: Long,
        dualCurrency: Boolean = false,
        quoteCurrency: String = "",
        quoteAmountMinor: Long = 0
    ): Long {
        val cnyCents = Math.round(amountMinor / 100.0 * cnyPerUnit * 100.0)
        // 没有可用汇率时不落库：写一条 cnyCents = 0 的账目会把统计做废，宁可让上层提示失败。
        if (amountMinor <= 0 || cnyCents <= 0) return -1L
        return dao.insert(
            TransactionEntity(
                title = title,
                note = note,
                amountMinor = amountMinor,
                currency = currency,
                cnyPerUnit = cnyPerUnit,
                cnyCents = cnyCents,
                type = type.name,
                category = category,
                occurredAt = occurredAt,
                dualCurrency = dualCurrency,
                quoteCurrency = if (dualCurrency) quoteCurrency else "",
                quoteAmountMinor = if (dualCurrency) quoteAmountMinor else 0
            )
        )
    }

    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun insertAll(items: List<TransactionEntity>) = dao.insertAllChunked(items)

    suspend fun getInRange(start: Long, end: Long): List<TransactionEntity> = dao.getInRange(start, end)

    suspend fun update(
        id: Long,
        title: String,
        note: String,
        amountMinor: Long,
        currency: String,
        cnyPerUnit: Double,
        type: TransactionType,
        category: String,
        occurredAt: Long,
        quoteAmountMinor: Long? = null
    ) {
        val existing = dao.get(id) ?: return
        // 编辑时保留该笔账单记账当时的汇率：只改备注/金额不会因当日汇率变化而改写历史折算，
        // 只有币种变化或原汇率缺失时才使用当前汇率兜底。
        val effectiveRate = if (existing.currency == currency && existing.cnyPerUnit > 0.0) {
            existing.cnyPerUnit
        } else {
            cnyPerUnit
        }
        val cnyCents = if (effectiveRate > 0.0) {
            Math.round(amountMinor / 100.0 * effectiveRate * 100.0)
        } else {
            // 无任何可用汇率时保留原折算值，至少不要把已有金额改成 0
            existing.cnyCents
        }
        // 双币种账单：用户直接改了第二币种金额就用改后的值，没改才按原比例随主金额缩放。
        val scaledQuote = when {
            quoteAmountMinor != null && quoteAmountMinor > 0 -> quoteAmountMinor
            existing.dualCurrency && existing.quoteAmountMinor > 0 && existing.amountMinor > 0 ->
                Math.round(existing.quoteAmountMinor.toDouble() * amountMinor / existing.amountMinor)
            else -> existing.quoteAmountMinor
        }
        dao.update(
            existing.copy(
                title = title,
                note = note,
                amountMinor = amountMinor,
                currency = currency,
                cnyPerUnit = effectiveRate,
                cnyCents = cnyCents,
                type = type.name,
                category = category,
                occurredAt = occurredAt,
                quoteAmountMinor = scaledQuote
            )
        )
    }

    suspend fun clearAll() = dao.clearAll()

    suspend fun isEmpty(): Boolean = dao.count() == 0

    /** 云端恢复：整体替换本地账本（先清空再分批写入，避免中途多次刷新） */
    suspend fun replaceAll(items: List<TransactionEntity>) {
        dao.clearAll()
        dao.insertAllChunked(items)
    }
}
