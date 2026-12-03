package com.ledger.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY occurredAt DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Insert
    suspend fun insert(item: TransactionEntity): Long

    @Insert
    suspend fun insertAll(items: List<TransactionEntity>)

    /** 大文件导入时分批写入，整体仍在一个事务内，避免中途触发多次 UI 刷新 */
    @androidx.room.Transaction
    suspend fun insertAllChunked(items: List<TransactionEntity>) {
        items.chunked(2000).forEach { insertAll(it) }
    }

    @Query("SELECT * FROM transactions WHERE occurredAt BETWEEN :start AND :end ORDER BY occurredAt ASC, id ASC")
    suspend fun getInRange(start: Long, end: Long): List<TransactionEntity>

    @Update
    suspend fun update(item: TransactionEntity)

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun get(id: Long): TransactionEntity?

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun count(): Int

    /** 某时间段内是否已有账目：提醒前用它判断「今天是否已经记过账」。 */
    @Query("SELECT COUNT(*) FROM transactions WHERE occurredAt >= :start AND occurredAt < :end")
    suspend fun countInRange(start: Long, end: Long): Int

    @Query("DELETE FROM transactions")
    suspend fun clearAll()
}

@Dao
interface CurrencyDao {
    @Query("SELECT * FROM custom_currencies ORDER BY code")
    fun observeAll(): Flow<List<CustomCurrencyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CustomCurrencyEntity)

    @Query("DELETE FROM custom_currencies WHERE code = :code")
    suspend fun delete(code: String)

    @Query("DELETE FROM custom_currencies")
    suspend fun clearAll()
}
