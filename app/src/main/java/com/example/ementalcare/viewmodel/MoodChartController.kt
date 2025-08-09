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

/**
 * ChartData bundles the LineData, X-axis labels and the per-day MoodEntity list used by the marker.
 */
data class ChartData(
    val lineData: LineData,
    val labels: List<String>,
    val dailyEntries: List<MoodEntity?> // oldest -> newest, size == labels.size
)

class MoodChartController(private val context: Context, private val repo: MoodRepository) {

    /**
     * Build LineData and X-axis labels for the last [days] days AND return the list of latest mood
     * entries per day so the view's Marker can show details.
     *
     * Returns ChartData (suspend).
     */
    suspend fun buildWeeklyData(days: Int = 7, moodOptions: List<MoodOption>): ChartData = withContext(Dispatchers.Default) {
        // Get the latest mood per day (oldest -> newest) from repository
        val dailyLatest: List<MoodEntity?> = repo.getLatestMoodPerDay(days) // already ordered oldest->newest

        // Build MPAndroidChart entries (x: 0..days-1, y: moodId.toFloat() or 0f if missing)
        val entries = ArrayList<Entry>(days)
        dailyLatest.forEachIndexed { idx, moodEntry ->
            val y = moodEntry?.moodId?.toFloat() ?: 0f
            entries.add(Entry(idx.toFloat(), y))
        }

        // Create a dataset
        val dataSet = LineDataSet(entries, "moods").apply {
            // Styling: keep this minimal — view will tweak more styling if needed
            // Hide the line (we render points only)
            color = ContextCompat.getColor(context, android.R.color.transparent)
            lineWidth = 0f
            setDrawValues(true)

            // Circle/point styling
            setDrawCircles(true)
            circleRadius = 10f
            setCircleColor(ContextCompat.getColor(context, R.color.purple_700))
            setDrawCircleHole(true)
            circleHoleRadius = 5f

            // set value formatter to empty here; the view may override if needed
            // valueFormatter will be set in the view (it has access to moodOptions)
        }

        val lineData = com.github.mikephil.charting.data.LineData(dataSet)

        // Build labels for last N days (oldest -> newest)
        val labels = buildLastNDaysLabels(days)

        ChartData(lineData = lineData, labels = labels, dailyEntries = dailyLatest)
    }

    private fun buildLastNDaysLabels(days: Int): List<String> {
        val labels = mutableListOf<String>()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -(days - 1))
        }
        val sdf = SimpleDateFormat("EEE", Locale.getDefault()) // Mon, Tue...
        repeat(days) {
            labels.add(sdf.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return labels
    }
}
