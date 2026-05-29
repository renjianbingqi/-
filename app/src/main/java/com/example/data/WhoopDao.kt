package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WhoopDao {
    @Query("SELECT * FROM whoop_records ORDER BY date DESC")
    fun getAllRecordsFlow(): Flow<List<WhoopRecord>>

    @Query("SELECT * FROM whoop_records ORDER BY date DESC LIMIT :limit")
    fun getRecentRecordsFlow(limit: Int): Flow<List<WhoopRecord>>

    @Query("SELECT * FROM whoop_records WHERE date = :date LIMIT 1")
    suspend fun getRecordForDate(date: String): WhoopRecord?

    @Query("SELECT * FROM whoop_records WHERE date = :date LIMIT 1")
    fun getRecordForDateFlow(date: String): Flow<WhoopRecord?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: WhoopRecord)

    @Delete
    suspend fun deleteRecord(record: WhoopRecord)

    @Query("DELETE FROM whoop_records")
    suspend fun clearAllRecords()
}
