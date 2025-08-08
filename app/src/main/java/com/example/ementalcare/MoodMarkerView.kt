package com.example.ementalcare

import android.content.Context
import android.view.View
import android.widget.TextView
import com.example.ementalcare.data.MoodEntry
import com.github.mikephil.charting.components.MarkerView

class MoodMarkerView(context: Context, layoutResource: Int) : MarkerView(context, layoutResource) {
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
