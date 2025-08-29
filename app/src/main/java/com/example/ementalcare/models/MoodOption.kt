// MoodOption.kt
package com.example.ementalcare.models

// UI model for a selectable mood option
data class MoodOption(
    val id: Int,
    val name: String,
    val emoji: String,
    val colorRes: Int,
    var isSelected: Boolean = false // selection state for UI
)
