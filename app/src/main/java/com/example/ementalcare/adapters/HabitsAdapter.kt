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

data class Habit(
    val id: Int = 0,
    val supabaseId: String? = null,
    val name: String = "",
    val description: String = "",
    val iconRes: Int = 0,
    var isCompleted: Boolean = false,
    val streak: Int = 0
)

class HabitsAdapter(
    val habits: MutableList<Habit>,
    private val onHabitToggled: (Habit, Boolean) -> Unit,
    private val onHabitDeleted: (Habit) -> Unit
) : RecyclerView.Adapter<HabitsAdapter.HabitViewHolder>() {

    inner class HabitViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val icon: ImageView       = itemView.findViewById(R.id.habit_icon)
        val name: TextView        = itemView.findViewById(R.id.habit_name)
        val description: TextView = itemView.findViewById(R.id.habit_description)
        val streak: TextView      = itemView.findViewById(R.id.habit_streak)
        val checkbox: CheckBox    = itemView.findViewById(R.id.habit_checkbox)
        val btnDelete: ImageButton= itemView.findViewById(R.id.btn_delete_habit)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HabitViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_habit, parent, false)
        return HabitViewHolder(view)
    }

    override fun onBindViewHolder(holder: HabitViewHolder, position: Int) {
        val habit = habits[position]

        // Bind icon and texts
        holder.icon.setImageResource(habit.iconRes)
        holder.name.text        = habit.name
        holder.description.text = habit.description
        holder.streak.text      = "${habit.streak} day streak"

        // set up checkbox state
        holder.checkbox.setOnCheckedChangeListener(null)
        holder.checkbox.isChecked = habit.isCompleted
        holder.checkbox.setOnCheckedChangeListener { _, isChecked ->
            habit.isCompleted = isChecked
            onHabitToggled(habit, isChecked)
        }

        // **Whole-card tap toggles checkbox immediately**
        holder.itemView.setOnClickListener {
            holder.checkbox.performClick()
        }

        // delete as before
        holder.btnDelete.setOnClickListener {
            onHabitDeleted(habit)
        }
    }

    override fun getItemCount(): Int = habits.size
}