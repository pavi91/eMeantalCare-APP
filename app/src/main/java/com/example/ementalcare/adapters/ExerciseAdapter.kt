// ExerciseAdapter.kt
package com.example.ementalcare.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.ementalcare.R

// simple data model for exercise item
data class ExerciseItem(val id: Int, val title: String, val description: String, val iconRes: Int)

// adapter for showing exercise list
class ExerciseAdapter(
    private val exercises: List<ExerciseItem>,
    private val onClick: (ExerciseItem) -> Unit
) : RecyclerView.Adapter<ExerciseAdapter.ExerciseViewHolder>() {

    // holder for exercise item views
    inner class ExerciseViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val icon: ImageView = itemView.findViewById(R.id.exercise_icon)
        val title: TextView = itemView.findViewById(R.id.exercise_title)
        val desc: TextView = itemView.findViewById(R.id.exercise_desc)
    }

    // inflate exercise item layout
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExerciseViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_exercise, parent, false)
        return ExerciseViewHolder(view)
    }

    // bind exercise data and click handler
    override fun onBindViewHolder(holder: ExerciseViewHolder, position: Int) {
        val item = exercises[position]
        holder.icon.setImageResource(item.iconRes)
        holder.title.text = item.title
        holder.desc.text = item.description
        holder.itemView.setOnClickListener { onClick(item) }
    }

    // return items count
    override fun getItemCount(): Int = exercises.size
}
