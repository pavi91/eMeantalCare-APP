package com.example.ementalcare.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.ementalcare.data.habit.HabitDao
import com.example.ementalcare.data.habit.HabitEntity
import com.example.ementalcare.data.mood.MoodDao
import com.example.ementalcare.data.mood.MoodEntry
import com.example.ementalcare.data.user.UserProfileDao
import com.example.ementalcare.data.user.UserProfileEntity

@Database(entities = [MoodEntry::class, UserProfileEntity::class, HabitEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun moodDao(): MoodDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun habitDao(): HabitDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "eMentalCare.db"           // unified DB name
                )
                    .fallbackToDestructiveMigration() // for now, simple migrations
                    .build()
                INSTANCE = instance
                instance
            }
    }
}