package com.example.ementalcare

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.ementalcare.R
import com.example.ementalcare.data.MoodEntry
import com.example.ementalcare.models.MoodOption
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.MarkerView
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter

class MoodChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private val chart: LineChart
    private var dailyEntries: List<MoodEntry?> = emptyList()
    private var moodOptionsMap: Map<Float, String> = emptyMap()

    init {
        LayoutInflater.from(context).inflate(R.layout.view_mood_chart, this, true)
        chart = findViewById(R.id.weekly_chart)
        setupDefaultChartAppearance()
    }

    private fun setupDefaultChartAppearance() {
        chart.apply {
            description.isEnabled = false
            setTouchEnabled(true)
            setPinchZoom(true)
            setDrawGridBackground(false)

            // don't autoscale min/max on data change (keeps stable layout)
            isAutoScaleMinMaxEnabled = false

            // No legend
            legend.isEnabled = false

            // Right Y axis off
            axisRight.isEnabled = false

            // Left axis: hide numeric labels, grid and axis line; prevent negatives
            axisLeft.apply {
                setDrawLabels(false)
                setDrawAxisLine(false)
                setDrawGridLines(false)
                axisMinimum = 0f
            }

            // X axis: bottom labels — style applied later and label list set at render()
            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                setDrawAxisLine(false)
                granularity = 1f
                textColor = Color.WHITE
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                labelRotationAngle = 0f
                // Add Y offset so labels sit below big emojis (more vertical spacing)
                yOffset = 12f
            }

            // Extra offsets: top (to make room for big emoji labels), bottom (for day labels)
            setExtraOffsets(dpToPx(8f), dpToPx(20f), dpToPx(8f), dpToPx(36f))

            // keep position across rotations where possible
            setKeepPositionOnRotation(true)
        }
    }

    /**
     * Render using controller-provided LineData and X-axis labels.
     * Pass moodOptions (list) and dailyEntries (list with MoodEntry? for each x index) so marker can show details.
     */
    fun render(lineData: LineData, xLabels: List<String>, moodOptions: List<MoodOption>? = null, dailyEntries: List<MoodEntry?>? = null) {
        // keep references for marker
        this.dailyEntries = dailyEntries ?: emptyList()
        moodOptionsMap = (moodOptions ?: emptyList()).associateBy({ it.id.toFloat() }, { it.emoji })

        // Style datasets: hide connecting lines, show circles + emoji values
        lineData.dataSets.forEach { ds ->
            if (ds is LineDataSet) {
                ds.apply {
                    // hide line (transparent) — show only points
                    color = Color.TRANSPARENT
                    lineWidth = 0f
                    setDrawFilled(false)

                    // show circles bigger for visibility
                    setDrawCircles(true)
                    circleRadius = 10f
                    setCircleColor(ContextCompat.getColor(context, R.color.purple_700))
                    setDrawCircleHole(true)
                    circleHoleRadius = 5f

                    // emoji labels above points (large)
                    valueTextSize = 36f          // enlarge emoji size (tweak as needed)
                    valueTextColor = Color.WHITE
                    valueTypeface = Typeface.DEFAULT_BOLD

                    // Use formatter that uses moodOptionsMap
                    valueFormatter = EmojiValueFormatter(moodOptionsMap)
                }
            }
        }

        // Apply X-axis labels
        chart.xAxis.valueFormatter = IndexAxisValueFormatter(xLabels)
        chart.data = lineData

        // Attach marker view so tapping shows details panel
        val marker = MoodMarkerView(context, R.layout.marker_mood)
        marker.setData(this.dailyEntries, moodOptionsMap)
        chart.marker = marker

        // Do not let chart auto-resize content — keep fixed viewport; rely on XML-defined height
        chart.invalidate()
        chart.animateY(300)
    }

    /** Small helper to convert dp to px floats */
    private fun dpToPx(dp: Float): Float =
        dp * context.resources.displayMetrics.density

    /**
     * Formatter mapping numeric mood id -> emoji string.
     * Returns empty string for 0 or unknown.
     */
    private class EmojiValueFormatter(private val map: Map<Float, String>) : ValueFormatter() {
        override fun getPointLabel(entry: com.github.mikephil.charting.data.Entry?): String {
            return map[entry?.y] ?: ""
        }

        override fun getFormattedValue(value: Float): String {
            return map[value] ?: ""
        }
    }

    /**
     * MarkerView: shows a small details panel when user taps a point.
     * Layout fields: marker_emoji, marker_mood_name, marker_mood_date, marker_mood_note.
     */
    private class MoodMarkerView(context: Context, layoutResource: Int) : MarkerView(context, layoutResource) {
        private val emojiTv: TextView = findViewById(R.id.marker_emoji)
        private val nameTv: TextView = findViewById(R.id.marker_mood_name)
        private val dateTv: TextView = findViewById(R.id.marker_mood_date)
        private val noteTv: TextView = findViewById(R.id.marker_mood_note)

        private var entries: List<MoodEntry?> = emptyList()
        private var emojiMap: Map<Float, String> = emptyMap()

        fun setData(entries: List<MoodEntry?>, emojiMap: Map<Float, String>) {
            this.entries = entries
            this.emojiMap = emojiMap
        }

        override fun refreshContent(e: com.github.mikephil.charting.data.Entry?, highlight: com.github.mikephil.charting.highlight.Highlight?) {
            super.refreshContent(e, highlight)
            val idx = e?.x?.toInt() ?: -1
            val mood = entries.getOrNull(idx)

            if (mood != null) {
                // emoji: try map first, else use mood.moodEmoji if present
                val emoji = emojiMap[mood.moodId.toFloat()] ?: mood.moodEmoji ?: ""
                emojiTv.text = emoji
                nameTv.text = mood.moodName ?: ""
                // format date
                val sdf = java.text.SimpleDateFormat("EEE, MMM d • hh:mm a", java.util.Locale.getDefault())
                dateTv.text = try {
                    sdf.format(java.util.Date(mood.timestamp))
                } catch (t: Throwable) {
                    ""
                }
                if (mood.note.isNullOrBlank()) {
                    noteTv.visibility = View.GONE
                } else {
                    noteTv.visibility = View.VISIBLE
                    noteTv.text = mood.note
                }
            } else {
                // No mood for that day
                emojiTv.text = ""
                nameTv.text = "No entry"
                dateTv.text = ""
                noteTv.visibility = View.GONE
            }
        }
    }

    /** expose chart if further changes needed outside */
    fun getChart(): LineChart = chart
}
