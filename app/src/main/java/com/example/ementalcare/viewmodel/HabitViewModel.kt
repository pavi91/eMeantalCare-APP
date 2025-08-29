// viewmodel/HabitViewModel.kt
package com.example.ementalcare.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ementalcare.data.habit.HabitEntity
import com.example.ementalcare.data.habit.HabitRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// ViewModel exposing habit list and CRUD actions
class HabitViewModel(private val repository: HabitRepository) : ViewModel() {

    // mapped flow from HabitEntity -> UI Habit
    val habits = repository.getAllHabits()
        .map { list ->
            list.map {
                com.example.ementalcare.adapters.Habit(
                    id = it.id,
                    supabaseId = it.supabaseId,
                    name = it.name,
                    description = it.description,
                    iconRes = it.iconRes,
                    isCompleted = it.isCompleted,
                    streak = it.streak
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // toggle completion state and persist
    fun toggleHabit(habit: HabitEntity, isCompleted: Boolean) {
        viewModelScope.launch {
            val updatedHabit = HabitEntity(
                id = habit.id,
                supabaseId = habit.supabaseId,
                name = habit.name,
                description = habit.description,
                iconRes = habit.iconRes,
                isCompleted = isCompleted,
                streak = if (isCompleted) habit.streak + 1 else 0,
                timestamp = System.currentTimeMillis()
            )
            repository.updateHabit(updatedHabit)
        }
    }

    // add new habit
    fun addHabit(habit: HabitEntity) {
        viewModelScope.launch { repository.insertHabit(habit) }
    }

    // delete habit
    fun deleteHabit(habitEntity: HabitEntity) {
        viewModelScope.launch { repository.deleteHabit(habitEntity) }
    }
}
