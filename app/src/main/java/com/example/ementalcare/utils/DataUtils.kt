package com.example.ementalcare.utils

import com.example.ementalcare.R
import com.example.ementalcare.adapters.Habit
import com.example.ementalcare.adapters.Resource
import com.example.ementalcare.adapters.ResourceType
import com.example.ementalcare.models.*

object DataUtils {

    fun getMoodOptions(): List<MoodOption> {
        return listOf(
            MoodOption(1, "Very Sad", "😢", R.color.mood_very_sad),
            MoodOption(2, "Sad", "😔", R.color.mood_sad),
            MoodOption(3, "Neutral", "😐", R.color.mood_neutral),
            MoodOption(4, "Happy", "😊", R.color.mood_happy),
            MoodOption(5, "Very Happy", "😄", R.color.mood_very_happy)
        )
    }

    fun getDefaultHabits(): List<Habit> {
        return listOf(
            Habit(1, "Sleep 8 Hours", "Get quality sleep for mental wellness", "", R.drawable.ic_sleep, false),
            Habit(2, "Drink Water", "Stay hydrated throughout the day", "", R.drawable.ic_water, false),
            Habit(3, "Exercise", "30 minutes of physical activity", "", R.drawable.ic_exercise, false),
            Habit(4, "Meditate", "10 minutes of mindfulness", "", R.drawable.ic_meditation, false),
            Habit(5, "Journal", "Write down thoughts and feelings", "", R.drawable.ic_journal, false),
            Habit(6, "Connect", "Reach out to friends or family", "", R.drawable.ic_social, false)
        )
    }

    fun getQuickActions(): List<QuickAction> {
        return listOf(
            QuickAction(1, "Breathe", R.drawable.ic_breathing, R.drawable.breathing_exercise_bg) { /* Breathing exercise */ },
            QuickAction(2, "Journal", R.drawable.ic_journal, R.drawable.article_card_bg) { /* Open journal */ },
            QuickAction(3, "Meditate", R.drawable.ic_meditation, R.drawable.stat_card_mindful) { /* Meditation */ },
            QuickAction(4, "Music", R.drawable.ic_music, R.drawable.stat_card_mood) { /* Relaxing music */ }
        )
    }

    fun getBreathingExercises(): List<Resource> {
        return listOf(
            Resource(1, "Box Breathing", "4-4-4-4 breathing pattern", R.drawable.ic_breathing, ResourceType.EXERCISE),
            Resource(2, "4-7-8 Technique", "Inhale 4, hold 7, exhale 8", R.drawable.ic_breathing, ResourceType.EXERCISE),
            Resource(3, "Triangle Breathing", "3-3-3 calming technique", R.drawable.ic_breathing, ResourceType.EXERCISE),
            Resource(4, "Deep Belly Breathing", "Focus on diaphragmatic breathing", R.drawable.ic_breathing, ResourceType.EXERCISE)
        )
    }

    fun getEducationalArticles(): List<Resource> {
        return listOf(
            Resource(1, "Managing Daily Anxiety", "Practical techniques for anxiety management", R.drawable.ic_article, ResourceType.ARTICLE),
            Resource(2, "Sleep and Mental Health", "The connection between sleep and wellness", R.drawable.ic_article, ResourceType.ARTICLE),
            Resource(3, "Stress Relief Techniques", "Quick methods to reduce stress", R.drawable.ic_article, ResourceType.ARTICLE),
            Resource(4, "Introduction to Mindfulness", "Getting started with mindful living", R.drawable.ic_article, ResourceType.ARTICLE),
            Resource(5, "Building Resilience", "Develop emotional strength and adaptability", R.drawable.ic_article, ResourceType.ARTICLE)
        )
    }

    fun getTodayStats(): List<TodayStat> {
        return listOf(
            TodayStat(1, "3", "Moods Logged", R.drawable.ic_mood, R.drawable.stat_card_mood),
            TodayStat(2, "4/6", "Habits Done", R.drawable.ic_habits, R.drawable.stat_card_habits),
            TodayStat(3, "7", "Day Streak", R.drawable.ic_streak, R.drawable.stat_card_streak),
            TodayStat(4, "15", "Min Mindful", R.drawable.ic_meditation, R.drawable.stat_card_mindful)
        )
    }
}

// Additional data models
data class TodayStat(
    val id: Int,
    val value: String,
    val label: String,
    val iconRes: Int,
    val backgroundRes: Int
)
