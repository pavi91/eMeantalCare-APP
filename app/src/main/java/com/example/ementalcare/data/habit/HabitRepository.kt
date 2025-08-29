// repository/HabitRepository.kt
package com.example.ementalcare.data.habit

import kotlinx.coroutines.flow.Flow

// repository wrapping HabitDao operations
class HabitRepository(private val habitDao: HabitDao) {
    fun getAllHabits(): Flow<List<HabitEntity>> = habitDao.getAllHabits()
    suspend fun insertHabit(habit: HabitEntity) = habitDao.insertHabit(habit)
    suspend fun updateHabit(habit: HabitEntity) = habitDao.updateHabit(habit)
    suspend fun deleteHabit(habit: HabitEntity) = habitDao.deleteHabit(habit)
}
