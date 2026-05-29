package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class WhoopRepository(private val whoopDao: WhoopDao) {

    val allRecords: Flow<List<WhoopRecord>> = whoopDao.getAllRecordsFlow()

    fun getRecordsFlow(limit: Int): Flow<List<WhoopRecord>> = whoopDao.getRecentRecordsFlow(limit)

    fun getRecordForDateFlow(date: String): Flow<WhoopRecord?> = whoopDao.getRecordForDateFlow(date)

    suspend fun getRecordForDate(date: String): WhoopRecord? = whoopDao.getRecordForDate(date)

    suspend fun insertRecord(record: WhoopRecord) {
        whoopDao.insertRecord(record)
    }

    suspend fun deleteRecord(record: WhoopRecord) {
        whoopDao.deleteRecord(record)
    }

    suspend fun seedMockDataIfEmpty() {
        val existing = whoopDao.getAllRecordsFlow().first()
        if (existing.isEmpty()) {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val calendar = Calendar.getInstance()

            // Pre-seed 7 days of historical athletic data
            // Strain: 0-21, Recovery: 0-100%, Sleep: 0-100%, Hours: 4-10
            val mockLogs = listOf(
                // Today (will be overridden on user login/log, or acts as baseline)
                MockDay(offset = 0, recovery = 82, strain = 12.4, sleep = 88, hrs = 7.8, hrv = 72, rhr = 52, workouts = 1, notes = "感觉充沛，上午进行了中强度跑步。"),
                MockDay(offset = 1, recovery = 45, strain = 17.2, sleep = 58, hrs = 6.0, hrv = 44, rhr = 60, workouts = 2, notes = "高负荷力量训练，睡眠时间偏少，身体有疲劳感。"),
                MockDay(offset = 2, recovery = 94, strain = 6.2, sleep = 96, hrs = 8.8, hrv = 88, rhr = 48, workouts = 0, notes = "充分恢复日，精力指数爆表！"),
                MockDay(offset = 3, recovery = 71, strain = 15.1, sleep = 79, hrs = 7.2, hrv = 65, rhr = 54, workouts = 1, notes = "进行了搏击操训练，出汗较多。"),
                MockDay(offset = 4, recovery = 33, strain = 18.5, sleep = 48, hrs = 5.2, hrv = 39, rhr = 63, workouts = 2, notes = "昨晚加班严重，睡眠质量极差，训练负荷过载。"),
                MockDay(offset = 5, recovery = 66, strain = 11.0, sleep = 82, hrs = 7.5, hrv = 58, rhr = 55, workouts = 1, notes = "骑行 20 公里，状态适中。"),
                MockDay(offset = 6, recovery = 81, strain = 9.5, sleep = 90, hrs = 8.2, hrv = 70, rhr = 51, workouts = 1, notes = "轻度核心训练，整体心肺状况优秀。")
            )

            for (mock in mockLogs) {
                val cal = Calendar.getInstance()
                cal.add(Calendar.DAY_OF_YEAR, -mock.offset)
                val dateStr = sdf.format(cal.time)
                whoopDao.insertRecord(
                    WhoopRecord(
                        date = dateStr,
                        recovery = mock.recovery,
                        strain = mock.strain,
                        sleepQuality = mock.sleep,
                        sleepHours = mock.hrs,
                        hrv = mock.hrv,
                        rhr = mock.rhr,
                        workoutCount = mock.workouts,
                        notes = mock.notes
                    )
                )
            }
        }
    }

    private data class MockDay(
        val offset: Int,
        val recovery: Int,
        val strain: Double,
        val sleep: Int,
        val hrs: Double,
        val hrv: Int,
        val rhr: Int,
        val workouts: Int,
        val notes: String
    )
}
