package com.example.ementalcare.models

data class QuickAction(
    val id: Int,
    val title: String,
    val iconRes: Int,
    val colorRes: Int,
    val action: () -> Unit
)