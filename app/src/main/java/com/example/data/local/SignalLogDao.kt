package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SignalLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: SignalLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<SignalLogEntity>)

    @Query("SELECT * FROM signal_logs ORDER BY timestampMillis DESC")
    fun getAllLogs(): Flow<List<SignalLogEntity>>

    @Query("SELECT * FROM signal_logs WHERE signalType = :type ORDER BY timestampMillis DESC")
    fun getLogsByType(type: String): Flow<List<SignalLogEntity>>

    @Query("SELECT * FROM signal_logs ORDER BY timestampMillis DESC LIMIT :limit")
    fun getRecentLogs(limit: Int): Flow<List<SignalLogEntity>>

    @Query("DELETE FROM signal_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM signal_logs")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM signal_logs")
    suspend fun getCount(): Int
}
