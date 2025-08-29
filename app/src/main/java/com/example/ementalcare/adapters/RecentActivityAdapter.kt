// RecentActivityAdapter.kt
package com.example.ementalcare.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.ementalcare.R
import com.example.ementalcare.data.habit.HabitEntity
import com.example.ementalcare.data.mood.MoodEntity

// adapter for mixed recent activities (mood or habit) with delete callback
class RecentActivityAdapter(
    private val items: MutableList<RecentActivityItem>,
    private val onDelete: (RecentActivityItem) -> Unit
) : RecyclerView.Adapter<RecentActivityAdapter.RecentViewHolder>() {

    // sealed types for recent activity items
    sealed class RecentActivityItem {
        data class MoodItem(val moodEntity: MoodEntity, val moodEmoji: String, val moodName: String, val whenText: String) : RecentActivityItem()
        data class HabitItem(val habitEntity: HabitEntity, val habitName: String, val whenText: String) : RecentActivityItem()
    }

    // holder for recent activity item views
    inner class RecentViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.activity_icon)
        val title: TextView = view.findViewById(R.id.activity_title)
        val subtitle: TextView = view.findViewById(R.id.activity_subtitle)
        val deleteBtn: ImageView = view.findViewById(R.id.activity_delete)
    }

    // inflate layout
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecentViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_recent_activity, parent, false)
        return RecentViewHolder(v)
    }

    // bind mood or habit item and wire delete
    override fun onBindViewHolder(holder: RecentViewHolder, position: Int) {
        val item = items[position]
        when (item) {
            is RecentActivityItem.MoodItem -> {
                holder.icon.setImageResource(R.drawable.ic_mood)
                holder.title.text = "${item.moodName} ${item.moodEmoji}"
                holder.subtitle.text = item.whenText
            }
            is RecentActivityItem.HabitItem -> {
                holder.icon.setImageResource(R.drawable.ic_habits)
                holder.title.text = item.habitName
                holder.subtitle.text = item.whenText
            }
        }
        holder.deleteBtn.setOnClickListener { onDelete(item) }
    }

    // return item count
    override fun getItemCount(): Int = items.size

    // replace list and refresh
    fun updateItems(newItems: List<RecentActivityItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }
}
