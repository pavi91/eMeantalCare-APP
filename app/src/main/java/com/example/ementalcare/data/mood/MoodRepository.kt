// data/mood/MoodRepository.kt
package com.example.ementalcare.data.mood

import android.content.Context
import com.example.ementalcare.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.*

// repository for mood-related business logic and DB access
class MoodRepository(private val context: Context) {

    private val db by lazy { AppDatabase.getDatabase(context) }

    // return latest mood per day for the last `days`
    suspend fun getLatestMoodPerDay(days: Int = 7): List<MoodEntity?> = withContext(Dispatchers.IO) {
        val allMoods = db.moodDao().getAllMoods() // newest -> oldest per DAO
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -(days - 1))
        }
        val result = mutableListOf<MoodEntity?>()
        for (i in 0 until days) {
            val dayStart = calendar.timeInMillis
            calendar.add(Calendar.DAY_OF_YEAR, 1)
            val dayEnd = calendar.timeInMillis - 1
            val moodForDay = allMoods
                .asSequence()
                .filter { it.timestamp in dayStart..dayEnd }
                .maxByOrNull { it.timestamp }
            result.add(moodForDay)
        }
        result
    }
}
