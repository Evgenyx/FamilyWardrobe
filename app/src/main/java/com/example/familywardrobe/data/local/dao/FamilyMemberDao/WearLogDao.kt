package com.example.familywardrobe.data.local.dao

import androidx.room.*
import com.example.familywardrobe.data.local.entity.WearLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WearLogDao {
    @Query("SELECT * FROM wear_log ORDER BY date DESC")
    fun getAllLogs(): Flow<List<WearLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: WearLogEntity)

    @Delete
    suspend fun deleteLog(log: WearLogEntity)
}