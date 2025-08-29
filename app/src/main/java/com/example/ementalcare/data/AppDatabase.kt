// AppDatabase.kt
package com.example.ementalcare.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.ementalcare.data.habit.HabitDao
import com.example.ementalcare.data.habit.HabitEntity
import com.example.ementalcare.data.habithistory.HabitHistoryDao
import com.example.ementalcare.data.habithistory.HabitHistoryEntity
import com.example.ementalcare.data.mood.MoodDao
import com.example.ementalcare.data.mood.MoodEntity
import com.example.ementalcare.data.moodhistory.MoodHistoryDao
import com.example.ementalcare.data.moodhistory.MoodHistoryEntity
import com.example.ementalcare.data.user.UserProfileDao
import com.example.ementalcare.data.user.UserProfileEntity
import com.example.ementalcare.data.usersubscription.UserSubscriptionDao
import com.example.ementalcare.data.usersubscription.UserSubscriptionEntity
import com.example.ementalcare.sync.SyncAction
import com.example.ementalcare.sync.SyncActionDao

// Room database exposing DAOs
@Database(
    entities = [
        HabitEntity::class, MoodEntity::class, UserProfileEntity::class,
        HabitHistoryEntity::class, MoodHistoryEntity::class,
        UserSubscriptionEntity::class, SyncAction::class
    ],
    version = 6
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun moodDao(): MoodDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun habitHistoryDao(): HabitHistoryDao
    abstract fun moodHistoryDao(): MoodHistoryDao
    abstract fun userSubscriptionDao(): UserSubscriptionDao
    abstract fun syncActionDao(): SyncActionDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        // get singleton DB instance
        fun getDatabase(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "eMentalCare.db")
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
    }
}
