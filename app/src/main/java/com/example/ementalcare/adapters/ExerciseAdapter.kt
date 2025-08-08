package com.example.ementalcare.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.ementalcare.R

data class ExerciseItem(
    val id: Int,
    val title: String,
    val description: String,
    val iconRes: Int
)

class ExerciseAdapter(
    private val exercises: List<ExerciseItem>,
    private val onClick: (ExerciseItem) -> Unit
) : RecyclerView.Adapter<ExerciseAdapter.ExerciseViewHolder>() {

    inner class ExerciseViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val icon: ImageView   = itemView.findViewById(R.id.exercise_icon)
        val title: TextView   = itemView.findViewById(R.id.exercise_title)
        val desc: TextView    = itemView.findViewById(R.id.exercise_desc)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExerciseViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_exercise, parent, false)
        return ExerciseViewHolder(view)
    }

    override fun onBindViewHolder(holder: ExerciseViewHolder, position: Int) {
        val item = exercises[position]
        holder.icon.setImageResource(item.iconRes)
        holder.title.text = item.title
        holder.desc.text = item.description
        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = exercises.size
}
