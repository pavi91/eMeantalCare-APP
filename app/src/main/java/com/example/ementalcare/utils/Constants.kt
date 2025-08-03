package com.example.ementalcare.utils

object Constants {

    // Crisis helpline numbers
    const val SUICIDE_PREVENTION_LIFELINE = "988"
    const val CRISIS_TEXT_LINE = "741741"
    const val EMERGENCY_SERVICES = "911"
    const val MENTAL_HEALTH_CRISIS_LINE = "1-800-950-6264"

    // Crisis text messages
    const val CRISIS_TEXT_MESSAGE = "HOME"

    // Animation durations
    const val ANIMATION_DURATION_SHORT = 200L
    const val ANIMATION_DURATION_MEDIUM = 300L
    const val ANIMATION_DURATION_LONG = 500L

    // Request codes
    const val REQUEST_CODE_NOTIFICATION_PERMISSION = 1001
    const val REQUEST_CODE_CALL_PERMISSION = 1002

    // Database constants
    const val DATABASE_NAME = "eMentalCare.db"
    const val DATABASE_VERSION = 1

    // Notification channels
    const val NOTIFICATION_CHANNEL_DAILY_REMINDER = "daily_reminder"
    const val NOTIFICATION_CHANNEL_MOOD_TRACKING = "mood_tracking"
    const val NOTIFICATION_CHANNEL_HABITS = "habits"

    // Intent extras
    const val EXTRA_FRAGMENT_TYPE = "fragment_type"
    const val EXTRA_MOOD_ID = "mood_id"
    const val EXTRA_HABIT_ID = "habit_id"

    // Fragment types
    const val FRAGMENT_DASHBOARD = "dashboard"
    const val FRAGMENT_MOOD = "mood"
    const val FRAGMENT_HABITS = "habits"
    const val FRAGMENT_RESOURCES = "resources"
    const val FRAGMENT_PROFILE = "profile"
}