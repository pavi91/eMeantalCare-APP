package com.example.ementalcare.data.mood

import android.content.Context
import com.example.ementalcare.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.*

class MoodRepository(private val context: Context) {

    private val db by lazy { AppDatabase.Companion.getDatabase(context) }

    /**
     * Returns a list of the most recent MoodEntity (or null) for each day
     * in the inclusive range [daysAgoStart .. 0] where daysAgoStart = days - 1.
     * The returned list size == days and is ordered oldest -> newest.
     */
    suspend fun getLatestMoodPerDay(days: Int = 7): List<MoodEntity?> = withContext(Dispatchers.IO) {
        val allMoods = db.moodDao().getAllMoods() // ordered newest -> oldest
        val calendar = Calendar.getInstance().apply {
            // set to start of today
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -(days - 1)) // move to oldest day
        }
        val result = mutableListOf<MoodEntity?>()
        for (i in 0 until days) {
            val dayStart = calendar.timeInMillis
            calendar.add(Calendar.DAY_OF_YEAR, 1)
            val dayEnd = calendar.timeInMillis - 1
            // find latest mood for that day
            val moodForDay = allMoods
                .asSequence()
                .filter { it.timestamp in dayStart..dayEnd }
                .maxByOrNull { it.timestamp }
            result.add(moodForDay)
        }
        result
    }
}
