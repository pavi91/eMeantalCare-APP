// HabitsAdapter.kt
package com.example.ementalcare.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.ementalcare.R

// UI habit model used in adapter
data class Habit(
    val id: Int = 0,
    val supabaseId: String? = null,
    val name: String = "",
    val description: String = "",
    val iconRes: Int = 0,
    var isCompleted: Boolean = false,
    val streak: Int = 0
)

// adapter for habit list with toggle and delete callbacks
class HabitsAdapter(
    val habits: MutableList<Habit>,
    private val onHabitToggled: (Habit, Boolean) -> Unit,
    private val onHabitDeleted: (Habit) -> Unit
) : RecyclerView.Adapter<HabitsAdapter.HabitViewHolder>() {

    // holder for habit item views
    inner class HabitViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val icon: ImageView = itemView.findViewById(R.id.habit_icon)
        val name: TextView = itemView.findViewById(R.id.habit_name)
        val description: TextView = itemView.findViewById(R.id.habit_description)
        val streak: TextView = itemView.findViewById(R.id.habit_streak)
        val checkbox: CheckBox = itemView.findViewById(R.id.habit_checkbox)
        val btnDelete: ImageButton = itemView.findViewById(R.id.btn_delete_habit)
    }

    // inflate habit item layout
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HabitViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_habit, parent, false)
        return HabitViewHolder(view)
    }

    // bind habit data, checkbox behavior and delete
    override fun onBindViewHolder(holder: HabitViewHolder, position: Int) {
        val habit = habits[position]
        holder.icon.setImageResource(habit.iconRes)
        holder.name.text = habit.name
        holder.description.text = habit.description
        holder.streak.text = "${habit.streak} day streak"

        holder.checkbox.setOnCheckedChangeListener(null)
        holder.checkbox.isChecked = habit.isCompleted
        holder.checkbox.setOnCheckedChangeListener { _, isChecked ->
            habit.isCompleted = isChecked
            onHabitToggled(habit, isChecked)
        }

        holder.itemView.setOnClickListener { holder.checkbox.performClick() }
        holder.btnDelete.setOnClickListener { onHabitDeleted(habit) }
    }

    // return habits count
    override fun getItemCount(): Int = habits.size
}
