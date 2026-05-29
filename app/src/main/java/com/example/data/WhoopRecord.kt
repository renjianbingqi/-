package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "whoop_records")
data class WhoopRecord(
    @PrimaryKey
    val date: String, // format: "yyyy-MM-dd"
    val recovery: Int, // 0 - 100 %
    val strain: Double, // 0.0 - 21.0
    val sleepQuality: Int, // 0 - 100 %
    val sleepHours: Double, // e.g., 7.2 hours
    val hrv: Int, // Heart Rate Variability (ms), typical: 30-120
    val rhr: Int, // Resting Heart Rate (bpm), typical: 45-80
    val workoutCount: Int = 0, // Number of exercise sessions logged today
    val notes: String = "" // Subjective fitness journal
)
