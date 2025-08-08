package com.example.ementalcare.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ementalcare.R
import com.google.android.material.floatingactionbutton.FloatingActionButton

class HabitsFragment : Fragment() {

    private lateinit var habitsRecycler: RecyclerView
    private lateinit var addHabitFab: FloatingActionButton

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_habits, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        setupHabitsRecycler()
        setupAddHabitFab()
    }

    private fun initViews(view: View) {
        habitsRecycler = view.findViewById(R.id.habits_recycler)
        addHabitFab = view.findViewById(R.id.add_habit_fab)
    }

    private fun setupHabitsRecycler() {
        habitsRecycler.layoutManager = LinearLayoutManager(context)
        // TODO: Setup habits adapter with predefined habits
        loadPredefinedHabits()
    }

    private fun setupAddHabitFab() {
        addHabitFab.setOnClickListener {
            showAddHabitDialog()
        }
    }

    private fun loadPredefinedHabits() {
        // Load predefined habits: sleep, hydration, journaling, physical activity
        // TODO: Implement habit loading logic
    }

    private fun showAddHabitDialog() {
        // Show dialog to add custom habit
        // TODO: Implement add habit dialog
    }
}