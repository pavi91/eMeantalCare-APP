// viewmodel/MoodChartController.kt
package com.example.ementalcare.viewmodel

import android.content.Context
import androidx.core.content.ContextCompat
import com.example.ementalcare.R
import com.example.ementalcare.data.mood.MoodEntity
import com.example.ementalcare.data.mood.MoodRepository
import com.example.ementalcare.models.MoodOption
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

// bundles chart data used by chart view
data class ChartData(val lineData: LineData, val labels: List<String>, val dailyEntries: List<MoodEntity?>)

// builds LineData and labels for mood chart
class MoodChartController(private val context: Context, private val repo: MoodRepository) {

    // build data for last `days` days (suspend)
    suspend fun buildWeeklyData(days: Int = 7, moodOptions: List<MoodOption>): ChartData = withContext(Dispatchers.Default) {
        val dailyLatest: List<MoodEntity?> = repo.getLatestMoodPerDay(days)
        val entries = ArrayList<Entry>(days)
        dailyLatest.forEachIndexed { idx, moodEntry ->
            val y = moodEntry?.moodId?.toFloat() ?: 0f
            entries.add(Entry(idx.toFloat(), y))
        }
        val dataSet = LineDataSet(entries, "moods").apply {
            color = ContextCompat.getColor(context, android.R.color.transparent)
            lineWidth = 0f
            setDrawValues(true)
            setDrawCircles(true)
            circleRadius = 10f
            setCircleColor(ContextCompat.getColor(context, R.color.purple_700))
            setDrawCircleHole(true)
            circleHoleRadius = 5f
        }
        val lineData = LineData(dataSet)
        val labels = buildLastNDaysLabels(days)
        ChartData(lineData = lineData, labels = labels, dailyEntries = dailyLatest)
    }

    // create weekday labels for x-axis
    private fun buildLastNDaysLabels(days: Int): List<String> {
        val labels = mutableListOf<String>()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -(days - 1))
        }
        val sdf = SimpleDateFormat("EEE", Locale.getDefault())
        repeat(days) {
            labels.add(sdf.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return labels
    }
}
