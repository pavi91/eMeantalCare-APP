// MoodSelectorAdapter.kt
package com.example.ementalcare.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.ementalcare.R
import com.example.ementalcare.models.MoodOption

// adapter for selecting a mood (single selection)
class MoodSelectorAdapter(
    private val moods: List<MoodOption>,
    private val onMoodSelected: (MoodOption) -> Unit
) : RecyclerView.Adapter<MoodSelectorAdapter.MoodViewHolder>() {

    // selected index
    private var selectedPosition = -1

    // holder for mood item views
    class MoodViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val emojiText: TextView = itemView.findViewById(R.id.mood_emoji)
        val nameText: TextView = itemView.findViewById(R.id.mood_name)
        val container: View = itemView.findViewById(R.id.mood_container)
    }

    // inflate mood selector layout
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MoodViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_mood_selector, parent, false)
        return MoodViewHolder(view)
    }

    // bind mood option and handle selection toggling
    override fun onBindViewHolder(holder: MoodViewHolder, position: Int) {
        val mood = moods[position]
        holder.emojiText.text = mood.emoji
        holder.nameText.text = mood.name
        holder.container.isSelected = position == selectedPosition

        holder.container.setOnClickListener {
            val currentPosition = holder.adapterPosition
            if (currentPosition == RecyclerView.NO_POSITION) return@setOnClickListener
            val previousPosition = selectedPosition
            selectedPosition = currentPosition
            notifyItemChanged(previousPosition)
            notifyItemChanged(selectedPosition)
            onMoodSelected(moods[currentPosition])
        }
    }

    // return mood count
    override fun getItemCount() = moods.size
}
