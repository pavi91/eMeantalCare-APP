package com.example.ementalcare.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import com.example.ementalcare.R
import com.example.ementalcare.data.mood.MoodEntity
import com.example.ementalcare.models.MoodOption
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import kotlin.math.roundToInt

class MoodChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private val chart: LineChart

    init {
        LayoutInflater.from(context)
            .inflate(R.layout.view_mood_chart, this, true)
        chart = findViewById(R.id.weekly_chart)
        setupAppearance()
    }

    private fun setupAppearance() {
        chart.run {
            // Disable all zoom and drag
            setScaleEnabled(false)
            setPinchZoom(false)
            isDoubleTapToZoomEnabled = false
            setTouchEnabled(false)

            // Padding so emojis & labels aren't clipped
            setViewPortOffsets(dp(20f), dp(20f), dp(20f), dp(20f))

            description.isEnabled = false
            setDrawGridBackground(false)

            // Enable tap highlight (for marker)
            isHighlightPerTapEnabled = true
            isHighlightPerDragEnabled = false

            legend.isEnabled = false
            axisRight.isEnabled = false

            // Y axis fixed [1..7]
            axisLeft.apply {
                setDrawLabels(false)
                setDrawAxisLine(false)
                setDrawGridLines(true)
                axisMinimum = 0f
                axisMaximum = 8f
            }

            // X axis at bottom inside
            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM_INSIDE
                setDrawGridLines(false)
                setDrawAxisLine(false)
                granularity = 1f
                textColor = Color.WHITE
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                yOffset = 4f
                setAvoidFirstLastClipping(true)
            }
        }
    }

    /**
     * @param lineData   your LineData with 7 entries
     * @param xLabels    7 day labels (Sat…Fri)
     * @param moodOptions mapping id→emoji
     * @param dailyEntries used by marker
     */
    fun render(
        lineData: LineData,
        xLabels: List<String>,
        moodOptions: List<MoodOption>,
        dailyEntries: List<MoodEntity?> = emptyList()
    ) {
        val emojiMap = moodOptions.associateBy({ it.id.toFloat() }, { it.emoji })

        lineData.dataSets.forEach { ds ->
            (ds as? LineDataSet)?.apply {
                color = Color.TRANSPARENT
                setDrawCircles(false)
                setDrawValues(true)
                valueTextSize = 28f
                valueTypeface = Typeface.DEFAULT_BOLD
                valueTextColor = Color.WHITE
                valueFormatter = object : ValueFormatter() {
                    override fun getFormattedValue(value: Float): String =
                        emojiMap[value] ?: ""
                }
                // no highlight at all
                isHighlightEnabled = false
            }
        }

        chart.xAxis.valueFormatter = IndexAxisValueFormatter(xLabels)
        chart.data = lineData
        chart.notifyDataSetChanged()
        chart.invalidate()
    }

    private fun dp(dp: Float): Float =
        (dp * resources.displayMetrics.density).roundToInt().toFloat()
}