// TodayStatsAdapter.kt
package com.example.ementalcare.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.ementalcare.R
import com.example.ementalcare.utils.TodayStat

// adapter for showing today's small stats
class TodayStatsAdapter(private val stats: MutableList<TodayStat>) : RecyclerView.Adapter<TodayStatsAdapter.StatViewHolder>() {

    // holder for stat item views
    inner class StatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val icon: ImageView = itemView.findViewById(R.id.stat_icon)
        val value: TextView = itemView.findViewById(R.id.stat_value)
        val label: TextView = itemView.findViewById(R.id.stat_label)
    }

    // inflate stat layout
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StatViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_today_stat, parent, false)
        return StatViewHolder(v)
    }

    // bind stat visuals and optional background
    override fun onBindViewHolder(holder: StatViewHolder, position: Int) {
        val s = stats[position]
        holder.icon.setImageResource(s.iconRes)
        holder.value.text = s.value
        holder.label.text = s.label
        if (s.backgroundRes != 0) holder.itemView.setBackgroundResource(s.backgroundRes)
    }

    // return stat count
    override fun getItemCount(): Int = stats.size

    // update stats list and refresh
    fun updateStats(newStats: List<TodayStat>) {
        stats.clear()
        stats.addAll(newStats)
        notifyDataSetChanged()
    }
}
