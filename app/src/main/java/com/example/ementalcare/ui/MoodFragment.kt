package com.example.ementalcare.ui

import android.os.Bundle
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ementalcare.R
import com.example.ementalcare.adapters.MoodHistoryAdapter
import com.example.ementalcare.adapters.MoodSelectorAdapter
import com.example.ementalcare.data.AppDatabase
import com.example.ementalcare.data.mood.MoodEntry
import com.example.ementalcare.data.mood.MoodRepository
import com.example.ementalcare.databinding.FragmentMoodBinding
import com.example.ementalcare.models.MoodOption
import com.example.ementalcare.viewmodel.MoodChartController
import kotlinx.coroutines.launch

class MoodFragment : Fragment(R.layout.fragment_mood) {

    private var _binding: FragmentMoodBinding? = null
    private val binding get() = _binding!!

    private lateinit var moodSelectorAdapter: MoodSelectorAdapter
    private var selectedMood: MoodOption? = null

    private lateinit var moodHistoryAdapter: MoodHistoryAdapter
    private val moodHistoryList = mutableListOf<MoodEntry>()

    private lateinit var chartController: MoodChartController
    private lateinit var moodRepo: MoodRepository

    private val moodOptions = listOf(
        MoodOption(1, "Happy",    "😄", R.color.green_500),
        MoodOption(2, "Sad",      "😢", R.color.blue_500),
        MoodOption(3, "Angry",    "😡", R.color.red_500),
        MoodOption(4, "Excited",  "🤩", R.color.yellow_500),
        MoodOption(5, "Tired",    "😴", R.color.gray_500),
        MoodOption(6, "Anxious",  "😰", R.color.purple_500),
        MoodOption(7, "Confident","😎", R.color.teal_500)
    )

    override fun onViewCreated(view: android.view.View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentMoodBinding.bind(view)

        // Set up mood selector grid
        moodSelectorAdapter = MoodSelectorAdapter(moodOptions) { mood ->
            selectedMood = mood
        }
        binding.moodSelector.apply {
            layoutManager = GridLayoutManager(requireContext(), 3)
            adapter = moodSelectorAdapter
        }

        // Set up history list
        moodHistoryAdapter = MoodHistoryAdapter(moodHistoryList)
        binding.moodHistoryRecycler.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = moodHistoryAdapter
        }

        // Save mood button
        binding.saveMoodBtn.setOnClickListener {
            val mood = selectedMood
            val note = binding.notesInput.text.toString().trim()
            if (mood == null) {
                Toast.makeText(requireContext(), "Please select a mood", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val entry = MoodEntry(
                moodId      = mood.id,
                moodName    = mood.name,
                moodEmoji   = mood.emoji,
                moodColorRes= mood.colorRes,
                note        = note
            )
            lifecycleScope.launch {
                AppDatabase.getDatabase(requireContext())
                    .moodDao()
                    .insertMood(entry)
                Toast.makeText(requireContext(), "Mood saved!", Toast.LENGTH_SHORT).show()
                loadMoodHistory()
                refreshChart()
            }
            selectedMood = null
            moodSelectorAdapter.notifyDataSetChanged()
            binding.notesInput.text = null
        }

        // Chart setup
        moodRepo = MoodRepository(requireContext())
        chartController = MoodChartController(requireContext(), moodRepo)
        loadMoodHistory()
        refreshChart()
    }

    private fun loadMoodHistory() {
        lifecycleScope.launch {
            val allMoods = AppDatabase.getDatabase(requireContext())
                .moodDao()
                .getAllMoods()
            moodHistoryList.apply {
                clear()
                addAll(allMoods)
            }
            moodHistoryAdapter.notifyDataSetChanged()
        }
    }

    private fun refreshChart() {
        lifecycleScope.launch {
            // Build chart data with dynamic labels
            val chartData = chartController.buildWeeklyData(
                days = 7,
                moodOptions = moodOptions
            )
            binding.moodChartView.render(
                lineData    = chartData.lineData,
                xLabels     = chartData.labels,
                moodOptions = moodOptions,
                dailyEntries= chartData.dailyEntries
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
