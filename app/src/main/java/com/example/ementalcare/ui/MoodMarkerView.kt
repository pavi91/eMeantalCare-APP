package com.example.ementalcare.ui

import android.content.Context
import android.widget.TextView
import com.example.ementalcare.R
import com.example.ementalcare.data.mood.MoodEntity
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.MarkerView
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.utils.MPPointF
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class MoodMarkerView(
    context: Context,
    layoutRes: Int
) : MarkerView(context, layoutRes) {

    private val emojiTv: TextView = findViewById(R.id.marker_emoji)
    private val nameTv: TextView  = findViewById(R.id.marker_mood_name)
    private val dateTv: TextView  = findViewById(R.id.marker_mood_date)
    private val noteTv: TextView  = findViewById(R.id.marker_mood_note)

    private var entries: List<MoodEntity?> = emptyList()
    private var emojiMap: Map<Float, String> = emptyMap()

    fun setData(entries: List<MoodEntity?>, emojiMap: Map<Float, String>) {
        this.entries = entries
        this.emojiMap = emojiMap
    }

    override fun refreshContent(e: Entry?, highlight: Highlight?) {
        super.refreshContent(e, highlight)
        val idx = e?.x?.toInt() ?: -1
        val mood = entries.getOrNull(idx)
        if (mood != null) {
            emojiTv.text = emojiMap[mood.moodId.toFloat()] ?: mood.moodEmoji
            nameTv.text  = mood.moodName ?: ""
            dateTv.text  = SimpleDateFormat(
                "EEE, MMM d • hh:mm a", Locale.getDefault()
            ).format(Date(mood.timestamp))
            if (mood.note.isNullOrBlank()) noteTv.visibility = GONE
            else {
                noteTv.visibility = VISIBLE
                noteTv.text = mood.note
            }
        } else {
            emojiTv.text = ""
            nameTv.text  = "No entry"
            dateTv.text  = ""
            noteTv.visibility = GONE
        }
    }

    override fun getOffset(): MPPointF {
        // center above
        return MPPointF(-width / 2f, -height - dp(8f))
    }

    override fun getOffsetForDrawingAtPoint(xPos: Float, yPos: Float): MPPointF {
        val base = getOffset()
        var offX = base.x
        var offY = base.y

        // get actual chart view
        val chart = chartView as? LineChart
        if (chart != null) {
            // content bounds
            val left = chart.viewPortHandler.contentLeft()
            val right = chart.viewPortHandler.contentRight()
            val top = chart.viewPortHandler.contentTop()

            // clamp horizontally
            if (xPos + offX < left) {
                offX = left - xPos + dp(4f)
            } else if (xPos + offX + width > right) {
                offX = right - xPos - width - dp(4f)
            }

            // clamp vertically (only top)
            if (yPos + offY < top) {
                offY = top - yPos + dp(4f)
            }
        }

        return MPPointF(offX, offY)
    }

    private fun dp(dp: Float): Float =
        (dp * resources.displayMetrics.density).roundToInt().toFloat()
}
