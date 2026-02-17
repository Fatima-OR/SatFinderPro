package com.example.satfinderpro.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query

@Dao
interface HistoryDao {
    @Insert
    suspend fun insert(history: AlignmentHistory)

    @Query("SELECT * FROM alignment_history ORDER BY date DESC")
    suspend fun getAllHistory(): List<AlignmentHistory>

    @Delete
    suspend fun delete(history: AlignmentHistory)
}
