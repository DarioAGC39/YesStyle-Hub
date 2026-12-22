package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface OpportunityDao {
    @Query("SELECT * FROM opportunities ORDER BY isOfficialVerified DESC, deadlineEpochMillis IS NULL ASC, deadlineEpochMillis ASC, lastUpdatedMillis DESC")
    fun observeAll(): Flow<List<OpportunityEntity>>

    @Query("SELECT * FROM opportunities")
    suspend fun getAllOnce(): List<OpportunityEntity>

    @Query("SELECT COUNT(*) FROM opportunities")
    suspend fun count(): Int

    @Query("SELECT id FROM opportunities")
    suspend fun getAllIds(): List<String>

    @Query("SELECT formUrl FROM opportunities")
    suspend fun getAllUrls(): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(items: List<OpportunityEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: OpportunityEntity)

    @Update
    suspend fun update(item: OpportunityEntity)

    @Query("UPDATE opportunities SET status = :status, lastUpdatedMillis = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE opportunities SET personalNotes = :notes, lastUpdatedMillis = :updatedAt WHERE id = :id")
    suspend fun updateNotes(id: String, notes: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM opportunities WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM scan_logs ORDER BY timestampMillis DESC LIMIT 20")
    fun observeScanLogs(): Flow<List<ScanLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScanLog(log: ScanLogEntity)
}
