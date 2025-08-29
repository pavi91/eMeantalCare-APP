// QuickAction model (models package)
package com.example.ementalcare.models

// Quick action descriptor used to render and invoke quick UI actions
data class QuickAction(
    val id: Int,
    val title: String,
    val iconRes: Int,
    val colorRes: Int,
    val action: () -> Unit // callback to execute when tapped
)
