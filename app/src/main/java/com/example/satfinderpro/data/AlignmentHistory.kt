package com.example.satfinderpro.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alignment_history")
data class AlignmentHistory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val satelliteName: String,
    val date: Long,
    val latitude: Double,
    val longitude: Double,
    val azimuth: Double,
    val elevation: Double
)
