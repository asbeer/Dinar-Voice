package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CreditRecordDao {

    @Query("SELECT * FROM credit_records ORDER BY timestampMillis DESC")
    fun getAllCredits(): Flow<List<CreditRecordEntity>>

    @Query("SELECT COALESCE(SUM(amountFils), 0) FROM credit_records WHERE timestampMillis >= :startOfDayMillis")
    fun getTodayTotalFils(startOfDayMillis: Long): Flow<Long>

    @Query("SELECT COUNT(*) FROM credit_records WHERE timestampMillis >= :startOfDayMillis")
    fun getTodayCount(startOfDayMillis: Long): Flow<Int>

    @Query("SELECT EXISTS(SELECT 1 FROM credit_records WHERE dedupKey = :dedupKey)")
    suspend fun existsByDedupKey(dedupKey: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: CreditRecordEntity): Long

    @Query("DELETE FROM credit_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM credit_records")
    suspend fun clearAll()
}
