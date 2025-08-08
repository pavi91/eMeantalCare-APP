package com.example.ementalcare.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ementalcare.R
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.card.MaterialCardView
import java.util.Calendar

class DashboardFragment : Fragment() {

    private lateinit var greetingText: TextView
    private lateinit var moodQuickLog: MaterialCardView
    private lateinit var todayStatsRecycler: RecyclerView
    private lateinit var quickActionsRecycler: RecyclerView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_dashboard, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        setupGreeting()
        setupQuickMoodLog()
        setupTodayStats()
        setupQuickActions()
    }

    private fun initViews(view: View) {
        greetingText = view.findViewById(R.id.greeting_text)
        moodQuickLog = view.findViewById(R.id.mood_quick_log)
        todayStatsRecycler = view.findViewById(R.id.today_stats_recycler)
        quickActionsRecycler = view.findViewById(R.id.quick_actions_recycler)
    }

    private fun setupGreeting() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when (hour) {
            in 0..11 -> "Good Morning"
            in 12..17 -> "Good Afternoon"
            else -> "Good Evening"
        }
        greetingText.text = "$greeting, User!"
    }

    private fun setupQuickMoodLog() {
        moodQuickLog.setOnClickListener {
            // Navigate to mood tracking
            (activity as? MainActivity)?.let { mainActivity ->
                mainActivity.findViewById<BottomNavigationView>(R.id.bottom_navigation)
                    .selectedItemId = R.id.nav_mood
            }
        }
    }

    private fun setupTodayStats() {
        todayStatsRecycler.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
        // TODO: Setup stats adapter
    }

    private fun setupQuickActions() {
        quickActionsRecycler.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
        // TODO: Setup quick actions adapter
    }
}