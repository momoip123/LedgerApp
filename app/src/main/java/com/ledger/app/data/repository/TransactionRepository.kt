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
        dualCurrency: Boolean = false
    ): Long {
        val cnyCents = Math.round(amountMinor / 100.0 * cnyPerUnit * 100.0)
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
                dualCurrency = dualCurrency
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
        occurredAt: Long
    ) {
        val existing = dao.get(id) ?: return
        val cnyCents = Math.round(amountMinor / 100.0 * cnyPerUnit * 100.0)
        dao.update(
            existing.copy(
                title = title,
                note = note,
                amountMinor = amountMinor,
                currency = currency,
                cnyPerUnit = cnyPerUnit,
                cnyCents = cnyCents,
                type = type.name,
                category = category,
                occurredAt = occurredAt
            )
        )
    }

    suspend fun clearAll() = dao.clearAll()

    suspend fun isEmpty(): Boolean = dao.count() == 0
}
