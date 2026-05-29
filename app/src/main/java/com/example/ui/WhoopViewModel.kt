package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.WhoopDatabase
import com.example.data.WhoopRecord
import com.example.data.WhoopRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

class WhoopViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WhoopRepository
    val allHistory: StateFlow<List<WhoopRecord>>
    val todayRecord: StateFlow<WhoopRecord?>

    private val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    fun getTodayDateString(): String = sdf.format(Date())

    init {
        val database = WhoopDatabase.getDatabase(application)
        repository = WhoopRepository(database.whoopDao())
        
        // Seed database with beautiful historical logs on first launch so the graphs are alive
        viewModelScope.launch {
            repository.seedMockDataIfEmpty()
        }

        allHistory = repository.allRecords
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

        // Observe only today's record dynamically
        val todayStr = getTodayDateString()
        todayRecord = repository.getRecordForDateFlow(todayStr)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null
            )
    }

    /**
     * Log daily physiological indicators and calculate updated Recovery and Sleep scores.
     */
    fun logPhysiologicalData(
        sleepHours: Double,
        hrv: Int,
        rhr: Int,
        notes: String
    ) {
        viewModelScope.launch {
            val dateStr = getTodayDateString()
            val existing = repository.getRecordForDate(dateStr)

            // 1. Calculate Sleep Quality (Target 8 hours)
            val sleepQuality = min(100, max(0, ((sleepHours / 8.0) * 100).toInt()))

            // 2. Calculate Recovery Score (Weighted HRV + RHR + Sleep)
            // Baseline averages: HRV = 65 ms, RHR = 56 bpm
            val hrvRatio = hrv.toDouble() / 65.0
            
            // RHR: lower is better. Under 56 is recovery booster, above 56 is drag.
            val rhrFactor = 1.2 - (rhr.toDouble() / 56.0) 
            val sleepFactor = sleepQuality.toDouble() / 100.0

            // Blend them to output 1%-99%
            val rawRecovery = (0.45 * hrvRatio + 0.35 * rhrFactor + 0.20 * sleepFactor) * 85.0
            val computedRecovery = min(99, max(1, rawRecovery.toInt()))

            // Keep existing strain if already logged, otherwise default baseline of 4.2
            val existingStrain = existing?.strain ?: 4.2
            val existingWorkouts = existing?.workoutCount ?: 0

            val record = WhoopRecord(
                date = dateStr,
                recovery = computedRecovery,
                strain = existingStrain,
                sleepQuality = sleepQuality,
                sleepHours = sleepHours,
                hrv = hrv,
                rhr = rhr,
                workoutCount = existingWorkouts,
                notes = notes
            )
            repository.insertRecord(record)
        }
    }

    /**
     * Add a cardiovascular workout session, compound the Cardiovascular Strain logarithmically.
     */
    fun logWorkout(
        durationMins: Double, // in minutes
        intensity: Int // 1 (Very light) to 10 (Max exertion)
    ) {
        viewModelScope.launch {
            val dateStr = getTodayDateString()
            val existing = repository.getRecordForDate(dateStr)

            // Base metrics if they haven't logged sleep yet
            val recovery = existing?.recovery ?: 60
            val sleepQuality = existing?.sleepQuality ?: 65
            val sleepHours = existing?.sleepHours ?: 7.0
            val hrv = existing?.hrv ?: 60
            val rhr = existing?.rhr ?: 58
            val notes = existing?.notes ?: ""
            val workoutsCount = (existing?.workoutCount ?: 0) + 1

            // Calculate workout strain contribution using exponential curve: Strain = 21 * (1 - e ^ (-x))
            val load = (durationMins * intensity) / 380.0
            val workoutStrain = 21.0 * (1.0 - exp(-load))

            // Combine with existing strain using custom WHOOP compound model
            // Multi workouts boost strain but are subject to logarithmic diminishing returns model
            val baseStrain = existing?.strain ?: 4.0
            val finalStrain = if (baseStrain <= 4.2) {
                // First actual workout of the day
                min(21.0, max(workoutStrain, 4.2))
            } else {
                // Compounding strain: add fractional intensity of the secondary work session
                min(21.0, baseStrain + (workoutStrain * 0.3))
            }

            // Rounded to 1 decimal place
            val roundedStrain = (Math.round(finalStrain * 10.0) / 10.0)

            val record = WhoopRecord(
                date = dateStr,
                recovery = recovery,
                strain = roundedStrain,
                sleepQuality = sleepQuality,
                sleepHours = sleepHours,
                hrv = hrv,
                rhr = rhr,
                workoutCount = workoutsCount,
                notes = if (notes.isEmpty()) "记录了1个运动训练" else "$notes | 进行了运动训练"
            )
            repository.insertRecord(record)
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.allRecords.first().forEach {
                repository.deleteRecord(it)
            }
            repository.seedMockDataIfEmpty()
        }
    }

    // Factory Class
    companion object {
        class Factory(private val application: Application) : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(WhoopViewModel::class.java)) {
                    return WhoopViewModel(application) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        }
    }
}
