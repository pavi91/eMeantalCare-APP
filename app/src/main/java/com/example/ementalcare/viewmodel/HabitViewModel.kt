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
                    it.supabaseId,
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

    fun addHabit(habit: HabitEntity) {
        viewModelScope.launch {
            repository.insertHabit(habit)
        }
    }

    fun deleteHabit(habitEntity: HabitEntity) {
        viewModelScope.launch {
            repository.deleteHabit(habitEntity)
        }
    }
}