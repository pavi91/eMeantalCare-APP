package com.example.ementalcare.models

data class MoodOption(
    val id: Int,
    val name: String,
    val emoji: String,
    val colorRes: Int,
    var isSelected: Boolean = false
)