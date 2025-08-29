package com.example.ementalcare.ui

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ementalcare.R
import com.example.ementalcare.adapters.QuickAction as AdapterQuickAction
import com.example.ementalcare.adapters.QuickActionsAdapter
import com.example.ementalcare.adapters.RecentActivityAdapter
import com.example.ementalcare.adapters.TodayStatsAdapter
import com.example.ementalcare.data.AppDatabase
import com.example.ementalcare.data.habit.HabitEntity
import com.example.ementalcare.data.mood.MoodEntity
import com.example.ementalcare.data.mood.MoodRepository
import com.example.ementalcare.data.usersubscription.UserSubscriptionRepository
import com.example.ementalcare.utils.TodayStat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

private const val TAG = "DashboardFragment"

class DashboardFragment : Fragment() {

    private var greetingText: TextView? = null
    private var profileCard: MaterialCardView? = null
    private var moodQuickLog: MaterialCardView? = null
    private var counsellingCard: MaterialCardView? = null
    private var counsellingIcon: ImageView? = null

    private var todayStatsRecycler: RecyclerView? = null
    private var quickActionsRecycler: RecyclerView? = null
    private var recentActivityRecycler: RecyclerView? = null

    private var todayStatsAdapter: TodayStatsAdapter? = null
    private var quickActionsAdapter: QuickActionsAdapter? = null
    private var recentActivityAdapter: RecentActivityAdapter? = null

    private lateinit var moodRepo: MoodRepository
    private val subRepo by lazy { UserSubscriptionRepository(requireContext()) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?) =
        inflater.inflate(R.layout.fragment_dashboard, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        greetingText = view.findViewById(R.id.greeting_text)
        profileCard = view.findViewById(R.id.profile_card)
        moodQuickLog = view.findViewById(R.id.mood_quick_log)
        counsellingCard = view.findViewById(R.id.counselling_card)
        counsellingIcon = counsellingCard?.findViewById(R.id.counselling_icon)

        todayStatsRecycler = view.findViewById(R.id.today_stats_recycler)
        quickActionsRecycler = view.findViewById(R.id.quick_actions_recycler)
        recentActivityRecycler = view.findViewById(R.id.recent_activity_recycler)

        moodRepo = MoodRepository(requireContext())

        setupGreeting()
        setupProfileNavigation()
        setupQuickMoodLog()

        // start counselling locked; observer will unlock when subscription is active
        setupCounsellingCard()

        setupTodayStats()
        setupQuickActions()
        setupRecentActivity()

        loadLiveStats()
        loadRecentActivity()

        // Observe subscription state and update counselling card lock/unlock
        observeSubscriptionForCounselling()
    }

    private fun setupGreeting() {
        lifecycleScope.launch {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val greeting = when (hour) {
                in 0..11 -> "Good Morning"
                in 12..17 -> "Good Afternoon"
                else -> "Good Evening"
            }

            val dao = AppDatabase.getDatabase(requireContext()).userProfileDao()
            val profile = withContext(Dispatchers.IO) { dao.getProfile() }
            val namePart = profile?.name?.takeIf { it.isNotBlank() }?.let { ", $it" } ?: ""
            greetingText?.text = "$greeting$namePart!"
        }
    }

    private fun setupProfileNavigation() {
        profileCard?.setOnClickListener {
            (activity as? MainActivity)?.findViewById<BottomNavigationView>(R.id.bottom_navigation)
                ?.selectedItemId = R.id.nav_profile
        }
        if (profileCard == null) {
            view?.findViewById<View?>(R.id.profile_image)?.setOnClickListener {
                (activity as? MainActivity)?.findViewById<BottomNavigationView>(R.id.bottom_navigation)
                    ?.selectedItemId = R.id.nav_profile
            }
        }
    }

    private fun setupQuickMoodLog() {
        moodQuickLog?.setOnClickListener {
            (activity as? MainActivity)?.findViewById<BottomNavigationView>(R.id.bottom_navigation)
                ?.selectedItemId = R.id.nav_mood
        }
    }

    private fun setupCounsellingCard() {
        // Start locked by default; observer will update state.
        setCounsellingLocked(true)
    }

    /**
     * Observe the user's subscription (from local Room) and lock/unlock counselling accordingly.
     * Will fetch the cached profile id from Room, then collect the subscription Flow for that profile.
     */
    private fun observeSubscriptionForCounselling() {
        lifecycleScope.launch {
            // fetch current profile id from Room (IO)
            val profile = withContext(Dispatchers.IO) {
                try {
                    AppDatabase.getDatabase(requireContext()).userProfileDao().getProfile()
                } catch (t: Throwable) {
                    Log.w(TAG, "Failed to load profile for subscription observation", t)
                    null
                }
            }

            if (profile == null) {
                // no profile -> keep counselling locked and prompt to sign in when tapped
                setCounsellingLocked(true)
                counsellingCard?.setOnClickListener {
                    Toast.makeText(requireContext(), "Sign in and subscribe to unlock counselling.", Toast.LENGTH_SHORT).show()
                }
                return@launch
            }

            // collect subscription flow lifecycle-aware
            lifecycleScope.launch {
                repeatOnLifecycle(Lifecycle.State.STARTED) {
                    subRepo.getSubscriptionForProfileFlow(profile.userId).collect { sub ->
                        try {
                            val expiresMillis: Long = when (val exp = sub?.expiresAt) {
                                is Long -> exp
                                is Number -> exp.toLong()
                                is String -> exp.toLongOrNull() ?: 0L
                                else -> 0L
                            }
                            val isActive = (sub?.isActive == true) && (expiresMillis > System.currentTimeMillis())
                            // unlock if active, otherwise lock
                            setCounsellingLocked(!isActive)
                        } catch (t: Throwable) {
                            Log.w(TAG, "Error evaluating subscription state", t)
                            setCounsellingLocked(true)
                        }
                    }
                }
            }
        }
    }

    private fun setCounsellingLocked(locked: Boolean) {
        requireActivity().runOnUiThread {
            if (locked) {
                counsellingCard?.isClickable = false
                counsellingCard?.alpha = 0.7f
                counsellingIcon?.setImageResource(R.drawable.ic_lock)
                counsellingCard?.setOnClickListener {
                    Toast.makeText(requireContext(), "Counselling is a premium feature. Subscribe to unlock.", Toast.LENGTH_SHORT).show()
                }
            } else {
                counsellingCard?.isClickable = true
                counsellingCard?.alpha = 1f
                counsellingIcon?.setImageResource(R.drawable.ic_arrow_forward)
                counsellingCard?.setOnClickListener {
                    val initiateSessionFragment = InitiateSessionFragment()
                    parentFragmentManager.beginTransaction()
                        .replace(R.id.fragment_container, initiateSessionFragment)
                        .addToBackStack(null)
                        .commit()
                }
            }
        }
    }

    private fun setupTodayStats() {
        todayStatsRecycler?.layoutManager = GridLayoutManager(requireContext(), 3, GridLayoutManager.VERTICAL, false)
        val startStats = mutableListOf(
            TodayStat(1, "0", "Moods Logged", R.drawable.ic_mood, R.drawable.stat_card_mood),
            TodayStat(2, "0/0", "Habits Done", R.drawable.ic_habits, R.drawable.stat_card_habits),
            TodayStat(3, "0", "Day Streak", R.drawable.ic_streak, R.drawable.stat_card_streak)
        )
        todayStatsAdapter = TodayStatsAdapter(startStats)
        todayStatsRecycler?.adapter = todayStatsAdapter
    }

    private fun setupQuickActions() {
        quickActionsRecycler?.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)

        val actions = listOf(
            AdapterQuickAction(1, "Articles", R.drawable.ic_article, R.drawable.article_card_bg) {
                (activity as? MainActivity)?.findViewById<BottomNavigationView>(R.id.bottom_navigation)
                    ?.selectedItemId = R.id.nav_resources
            },
            AdapterQuickAction(2, "Breathe", R.drawable.ic_breathing, R.drawable.breathing_exercise_bg) {
                (activity as? MainActivity)?.findViewById<BottomNavigationView>(R.id.bottom_navigation)
                    ?.selectedItemId = R.id.nav_resources
            },
            AdapterQuickAction(3, "Habits", R.drawable.ic_habits, R.drawable.stat_card_habits) {
                (activity as? MainActivity)?.findViewById<BottomNavigationView>(R.id.bottom_navigation)
                    ?.selectedItemId = R.id.nav_habits
            },
            AdapterQuickAction(4, "Weekly Chart", R.drawable.ic_chart, R.drawable.stat_card_mood) {
                val fragment = MoodFragment().apply {
                    arguments = Bundle().apply { putBoolean("scrollToChart", true) }
                }
                requireActivity().supportFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .commit()
                (activity as? MainActivity)?.findViewById<BottomNavigationView>(R.id.bottom_navigation)
                    ?.selectedItemId = R.id.nav_mood
            }
        )

        quickActionsAdapter = QuickActionsAdapter(actions)
        quickActionsRecycler?.adapter = quickActionsAdapter
    }

    private fun setupRecentActivity() {
        recentActivityRecycler?.layoutManager = LinearLayoutManager(requireContext())
        recentActivityAdapter = RecentActivityAdapter(mutableListOf()) { item ->
            when (item) {
                is RecentActivityAdapter.RecentActivityItem.MoodItem -> confirmAndDeleteMood(item.moodEntity)
                is RecentActivityAdapter.RecentActivityItem.HabitItem -> confirmAndDeleteHabit(item.habitEntity)
            }
        }
        recentActivityRecycler?.adapter = recentActivityAdapter
    }

    private fun confirmAndDeleteMood(entry: MoodEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete entry")
            .setMessage("Delete this mood entry?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch(Dispatchers.IO) {
                    try {
                        AppDatabase.getDatabase(requireContext()).moodDao().deleteMood(entry)
                        loadRecentActivity()
                        loadLiveStats()
                    } catch (t: Throwable) {
                        Log.e(TAG, "Failed deleting mood: ${t.message}")
                    }
                }
            }
            .show()
    }

    private fun confirmAndDeleteHabit(habit: HabitEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete habit")
            .setMessage("Delete this habit?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch(Dispatchers.IO) {
                    try {
                        AppDatabase.getDatabase(requireContext()).habitDao().deleteHabit(habit)
                        loadRecentActivity()
                        loadLiveStats()
                    } catch (t: Throwable) {
                        Log.e(TAG, "Failed deleting habit: ${t.message}")
                    }
                }
            }
            .show()
    }

    private fun loadLiveStats() {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(requireContext())

            val allMoods = withContext(Dispatchers.IO) { db.moodDao().getAllMoods() }
            val todayStart = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val todayEnd = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
            }.timeInMillis

            val moodsToday = allMoods.count { it.timestamp in todayStart..todayEnd }

            val habitsList = withContext(Dispatchers.IO) {
                try { db.habitDao().getAllHabits().first() } catch (t: Throwable) { emptyList() }
            }
            val totalHabits = habitsList.size
            val doneHabits = habitsList.count { it.isCompleted }

            val daysToCheck = 30
            val latestPerDay = withContext(Dispatchers.IO) { moodRepo.getLatestMoodPerDay(daysToCheck) }
            var streak = 0
            for (i in latestPerDay.indices.reversed()) {
                val entry = latestPerDay[i]
                if (entry != null) {
                    streak += 1
                } else {
                    break
                }
            }

            val stats = listOf(
                TodayStat(1, moodsToday.toString(), "Moods Logged", R.drawable.ic_mood, R.drawable.stat_card_mood),
                TodayStat(2, if (totalHabits > 0) "$doneHabits/$totalHabits" else "0/0", "Habits Done", R.drawable.ic_habits, R.drawable.stat_card_habits),
                TodayStat(3, streak.toString(), "Day Streak", R.drawable.ic_streak, R.drawable.stat_card_streak)
            )

            withContext(Dispatchers.Main) {
                todayStatsAdapter?.updateStats(stats)
            }
        }
    }

    private fun loadRecentActivity() {
        lifecycleScope.launch {
            val db = AppDatabase.getDatabase(requireContext())

            val moods = withContext(Dispatchers.IO) { db.moodDao().getAllMoods() }
            val recentMoods = moods.take(6)

            val habits = withContext(Dispatchers.IO) {
                try { db.habitDao().getAllHabits().first() } catch (t: Throwable) { emptyList() }
            }
            val recentHabitsCompleted = habits.filter { it.isCompleted }.take(6)

            val items = mutableListOf<RecentActivityAdapter.RecentActivityItem>()
            val sdf = SimpleDateFormat("MMM dd, yyyy hh:mm a", Locale.getDefault())

            recentMoods.forEach { m ->
                items.add(
                    RecentActivityAdapter.RecentActivityItem.MoodItem(
                        moodEntity = m,
                        moodEmoji = m.moodEmoji,
                        moodName = m.moodName,
                        whenText = try { sdf.format(Date(m.timestamp)) } catch (_: Throwable) { "Recently" }
                    )
                )
            }

            recentHabitsCompleted.forEach { h ->
                items.add(RecentActivityAdapter.RecentActivityItem.HabitItem(habitEntity = h, habitName = h.name, whenText = "Completed"))
            }

            withContext(Dispatchers.Main) {
                recentActivityAdapter?.updateItems(items)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        greetingText = null
        profileCard = null
        moodQuickLog = null
        counsellingCard = null
        todayStatsRecycler = null
        quickActionsRecycler = null
        recentActivityRecycler = null
        todayStatsAdapter = null
        quickActionsAdapter = null
        recentActivityAdapter = null
    }
}
