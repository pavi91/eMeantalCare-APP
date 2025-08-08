package com.example.ementalcare.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ementalcare.data.habit.HabitEntity
import com.example.ementalcare.data.habit.HabitRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class HabitViewModel(private val repository: HabitRepository) : ViewModel() {

    // Map HabitEntity to UI Habit model (adapter expects Habit, not HabitEntity)
    val habits = repository.getAllHabits()
        .map { list ->
            list.map {
                com.example.ementalcare.adapters.Habit(
                    id = it.id,
                    name = it.name,
                    description = it.description,
                    iconRes = it.iconRes,
                    isCompleted = it.isCompleted,
                    streak = it.streak
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun toggleHabit(habit: HabitEntity, isCompleted: Boolean) {
        viewModelScope.launch {
            val updatedHabit = HabitEntity(
                id = habit.id,
                name = habit.name,
                description = habit.description,
                iconRes = habit.iconRes,
                isCompleted = isCompleted,
                streak = if (isCompleted) habit.streak + 1 else 0
            )
            repository.updateHabit(updatedHabit)
        }
    }

    fun addHabit(name: String, description: String, icon: Int) {
        viewModelScope.launch {
            val newHabit = HabitEntity(name = name, description = description, iconRes = icon)
            repository.insertHabit(newHabit)
        }
    }

    fun deleteHabit(habitEntity: HabitEntity) {
        viewModelScope.launch {
            repository.deleteHabit(habitEntity)
        }
    }
}
