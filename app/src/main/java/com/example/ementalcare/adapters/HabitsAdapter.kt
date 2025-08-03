package com.example.ementalcare.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.ementalcare.R

data class Habit(
    val id: Int,
    val name: String,
    val description: String,
    val iconRes: Int,
    var isCompleted: Boolean = false,
    val streak: Int = 0
)

class HabitsAdapter(
    private val habits: MutableList<Habit>,
    private val onHabitToggled: (Habit, Boolean) -> Unit
) : RecyclerView.Adapter<HabitsAdapter.HabitViewHolder>() {

    class HabitViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val icon: ImageView = itemView.findViewById(R.id.habit_icon)
        val name: TextView = itemView.findViewById(R.id.habit_name)
        val description: TextView = itemView.findViewById(R.id.habit_description)
        val checkbox: CheckBox = itemView.findViewById(R.id.habit_checkbox)
        val streak: TextView = itemView.findViewById(R.id.habit_streak)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HabitViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_habit, parent, false)
        return HabitViewHolder(view)
    }

    override fun onBindViewHolder(holder: HabitViewHolder, position: Int) {
        val habit = habits[position]

        holder.icon.setImageResource(habit.iconRes)
        holder.name.text = habit.name
        holder.description.text = habit.description
        holder.checkbox.isChecked = habit.isCompleted
        holder.streak.text = "${habit.streak} day streak"

        holder.checkbox.setOnCheckedChangeListener { _, isChecked ->
            habit.isCompleted = isChecked
            onHabitToggled(habit, isChecked)
        }

        holder.itemView.setOnClickListener {
            holder.checkbox.toggle()
        }
    }

    override fun getItemCount() = habits.size
}