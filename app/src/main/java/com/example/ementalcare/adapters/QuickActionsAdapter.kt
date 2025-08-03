package com.example.ementalcare.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.ementalcare.R
import com.example.ementalcare.models.QuickAction

data class QuickAction(
    val id: Int,
    val title: String,
    val iconRes: Int,
    val colorRes: Int,
    val action: () -> Unit
)

class QuickActionsAdapter(
    private val actions: List<QuickAction>
) : RecyclerView.Adapter<QuickActionsAdapter.ActionViewHolder>() {

    class ActionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val icon: ImageView = itemView.findViewById(R.id.action_icon)
        val title: TextView = itemView.findViewById(R.id.action_title)
        val container: View = itemView.findViewById(R.id.action_container)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ActionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_quick_action, parent, false)
        return ActionViewHolder(view)
    }

    override fun onBindViewHolder(holder: ActionViewHolder, position: Int) {
        val action = actions[position]

        holder.icon.setImageResource(action.iconRes)
        holder.title.text = action.title
        holder.container.setBackgroundResource(action.colorRes)

        holder.container.setOnClickListener {
            action.action.invoke()
        }
    }

    override fun getItemCount() = actions.size
}
