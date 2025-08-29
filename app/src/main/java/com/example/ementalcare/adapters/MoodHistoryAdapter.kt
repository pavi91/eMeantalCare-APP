// MoodHistoryAdapter.kt
package com.example.ementalcare.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.ementalcare.R
import com.example.ementalcare.data.mood.MoodEntity
import java.text.SimpleDateFormat
import java.util.*

// adapter for mood history list with delete callback
class MoodHistoryAdapter(
    private val moodHistory: MutableList<MoodEntity>,
    private val onDelete: (MoodEntity) -> Unit
) : RecyclerView.Adapter<MoodHistoryAdapter.MoodHistoryViewHolder>() {

    // formatter for timestamps
    private val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())

    // holder for mood history item views
    inner class MoodHistoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val moodEmoji: TextView = itemView.findViewById(R.id.mood_emoji)
        val moodName: TextView = itemView.findViewById(R.id.mood_name)
        val timestamp: TextView = itemView.findViewById(R.id.mood_timestamp)
        val notes: TextView = itemView.findViewById(R.id.mood_notes)
        val deleteBtn: ImageView = itemView.findViewById(R.id.mood_delete)
    }

    // inflate mood history layout
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MoodHistoryViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_mood_history, parent, false)
        return MoodHistoryViewHolder(view)
    }

    // bind mood entry and show/hide notes
    override fun onBindViewHolder(holder: MoodHistoryViewHolder, position: Int) {
        val entry = moodHistory[position]
        holder.moodEmoji.text = entry.moodEmoji
        holder.moodName.text = entry.moodName
        holder.timestamp.text = dateFormat.format(Date(entry.timestamp))

        if (entry.note.isNullOrBlank()) holder.notes.visibility = View.GONE else {
            holder.notes.visibility = View.VISIBLE
            holder.notes.text = entry.note
        }

        holder.deleteBtn.setOnClickListener { onDelete(entry) }
    }

    // return entries count
    override fun getItemCount(): Int = moodHistory.size

    // replace list and refresh
    fun updateList(newList: List<MoodEntity>) {
        moodHistory.clear()
        moodHistory.addAll(newList)
        notifyDataSetChanged()
    }
}
