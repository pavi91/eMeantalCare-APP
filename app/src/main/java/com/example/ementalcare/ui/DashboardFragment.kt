package com.example.ementalcare.ui

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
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

    private var todayStatsRecycler: RecyclerView? = null
    private var quickActionsRecycler: RecyclerView? = null
    private var recentActivityRecycler: RecyclerView? = null

    private var todayStatsAdapter: TodayStatsAdapter? = null
    private var quickActionsAdapter: QuickActionsAdapter? = null
    private var recentActivityAdapter: RecentActivityAdapter? = null

    private lateinit var moodRepo: MoodRepository

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?) =
        inflater.inflate(R.layout.fragment_dashboard, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        greetingText = view.findViewById(R.id.greeting_text)
        profileCard = view.findViewById(R.id.profile_card) // if you named the profile card; if not, see note below
        moodQuickLog = view.findViewById(R.id.mood_quick_log)
        counsellingCard = view.findViewById(R.id.counselling_card)

        todayStatsRecycler = view.findViewById(R.id.today_stats_recycler)
        quickActionsRecycler = view.findViewById(R.id.quick_actions_recycler)
        recentActivityRecycler = view.findViewById(R.id.recent_activity_recycler)

        moodRepo = MoodRepository(requireContext())

        setupGreeting()
        setupProfileNavigation()
        setupQuickMoodLog()
        setupCounsellingCard()
        setupTodayStats()
        setupQuickActions()
        setupRecentActivity()

        loadLiveStats()
        loadRecentActivity()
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
        // Profile image redirect -> Profile tab
        // If your profile image is inside a card with id profile_card, set it in layout.
        // If not present, you can set click on the small MaterialCardView wrapper used in fragment header.
        profileCard?.setOnClickListener {
            (activity as? MainActivity)?.findViewById<BottomNavigationView>(R.id.bottom_navigation)
                ?.selectedItemId = R.id.nav_profile
        }
        // if profileCard is null, try setting click on the ImageView id directly
        if (profileCard == null) {
            view?.findViewById<View?>(R.id.profile_image)?.setOnClickListener {
                (activity as? MainActivity)?.findViewById<BottomNavigationView>(R.id.bottom_navigation)
                    ?.selectedItemId = R.id.nav_profile
            }
        }
    }

    private fun setupQuickMoodLog() {
        moodQuickLog?.setOnClickListener {
            // open mood tab
            (activity as? MainActivity)?.findViewById<BottomNavigationView>(R.id.bottom_navigation)
                ?.selectedItemId = R.id.nav_mood
        }
    }

    private fun setupCounsellingCard() {
        counsellingCard?.setOnClickListener {
            val initiateSessionFragment = InitiateSessionFragment()

            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, initiateSessionFragment) // fragment_container = FrameLayout in your Activity
                .addToBackStack(null) // So user can press back to return
                .commit()
        }
    }


    private fun setupTodayStats() {
        // Use grid with 3 columns so all 3 stats are visible and share width evenly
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

        // Build specific actions: Articles, Breathe (redirect to resources), Habits (redirect to habits),
        // Weekly chart — opens mood fragment and scrolls to chart.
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
                // Directly load MoodFragment with an argument to scroll to chart
                val fragment = MoodFragment().apply {
                    arguments = Bundle().apply { putBoolean("scrollToChart", true) }
                }
                requireActivity().supportFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .commit()
                // update bottom nav selected state too (optional)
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
            // delete callback from adapter
            when (item) {
                is RecentActivityAdapter.RecentActivityItem.MoodItem -> {
                    confirmAndDeleteMood(item.moodEntity)
                }
                is RecentActivityAdapter.RecentActivityItem.HabitItem -> {
                    confirmAndDeleteHabit(item.habitEntity)
                }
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
                        // refresh lists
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
                        // refresh lists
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

            // moods today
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

            // habits snapshot
            val habitsList = withContext(Dispatchers.IO) {
                try { db.habitDao().getAllHabits().first() } catch (t: Throwable) { emptyList() }
            }
            val totalHabits = habitsList.size
            val doneHabits = habitsList.count { it.isCompleted }

            // compute streak using MoodRepository: consecutive days up to today where mood exists
            val daysToCheck = 30
            val latestPerDay = withContext(Dispatchers.IO) { moodRepo.getLatestMoodPerDay(daysToCheck) } // oldest->newest
            var streak = 0
            // iterate newest->oldest
            for (i in latestPerDay.indices.reversed()) {
                val entry = latestPerDay[i]
                if (entry != null) {
                    streak += 1
                } else {
                    // break once a day without entry is encountered (streak broken)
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

            val moods = withContext(Dispatchers.IO) { db.moodDao().getAllMoods() } // newest->oldest
            val recentMoods = moods.take(6)

            val habits = withContext(Dispatchers.IO) {
                try { db.habitDao().getAllHabits().first() } catch (t: Throwable) { emptyList() }
            }
            // recent habits: show completed ones first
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
