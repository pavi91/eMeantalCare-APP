// ResourcesAdapter.kt
package com.example.ementalcare.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.ementalcare.R

// model for resource entry
data class Resource(
    val id: Int,
    val title: String,
    val description: String,
    val iconRes: Int,
    val type: ResourceType,
    val content: String? = null,
    val url: String? = null
)

enum class ResourceType { ARTICLE, EXERCISE, VIDEO, AUDIO }

// adapter for resource list with click callback
class ResourcesAdapter(private val resources: List<Resource>, private val onResourceClicked: (Resource) -> Unit) :
    RecyclerView.Adapter<ResourcesAdapter.ResourceViewHolder>() {

    // holder for resource item views
    inner class ResourceViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val icon: ImageView = itemView.findViewById(R.id.resource_icon)
        val title: TextView = itemView.findViewById(R.id.resource_title)
        val description: TextView = itemView.findViewById(R.id.resource_description)
        val typeBadge: TextView = itemView.findViewById(R.id.resource_type)
    }

    // inflate resource layout
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ResourceViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_resources, parent, false)
        return ResourceViewHolder(view)
    }

    // bind resource visuals and click
    override fun onBindViewHolder(holder: ResourceViewHolder, position: Int) {
        val res = resources[position]
        holder.icon.setImageResource(res.iconRes)
        holder.title.text = res.title
        holder.description.text = res.description
        holder.typeBadge.text = res.type.name.lowercase().replaceFirstChar(Char::uppercase)
        holder.itemView.setOnClickListener { onResourceClicked(res) }
    }

    // return resources count
    override fun getItemCount(): Int = resources.size
}
