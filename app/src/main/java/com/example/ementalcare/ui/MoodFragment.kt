package com.example.ementalcare.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ementalcare.R
import com.example.ementalcare.adapters.MoodHistoryAdapter
import com.example.ementalcare.adapters.MoodSelectorAdapter
import com.example.ementalcare.data.AppDatabase
import com.example.ementalcare.data.mood.MoodEntity
import com.example.ementalcare.data.mood.MoodRepository
import com.example.ementalcare.databinding.FragmentMoodBinding
import com.example.ementalcare.models.MoodOption
import com.example.ementalcare.viewmodel.MoodChartController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class MoodFragment : Fragment() {

    private var _binding: FragmentMoodBinding? = null
    private val binding get() = _binding!!

    private lateinit var moodSelectorAdapter: MoodSelectorAdapter
    private var selectedMood: MoodOption? = null

    private lateinit var moodHistoryAdapter: MoodHistoryAdapter
    private val moodHistoryList = mutableListOf<MoodEntity>()

    private lateinit var moodRepo: MoodRepository
    private lateinit var chartController: MoodChartController

    private val moodOptions = listOf(
        MoodOption(1, "Happy",   "😄", R.color.green_500),
        MoodOption(2, "Sad",     "😢", R.color.blue_500),
        MoodOption(3, "Angry",   "😡", R.color.red_500),
        MoodOption(4, "Excited", "🤩", R.color.yellow_500),
        MoodOption(5, "Tired",   "😴", R.color.gray_500),
        MoodOption(6, "Anxious", "😰", R.color.purple_500),
        MoodOption(7, "Confident","😎", R.color.teal_500)
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?) =
        FragmentMoodBinding.inflate(inflater, container, false).also { _binding = it }.root

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // selector grid
        moodSelectorAdapter = MoodSelectorAdapter(moodOptions) { selectedMood = it }
        binding.moodSelector.apply {
            layoutManager = GridLayoutManager(requireContext(), 3)
            adapter = moodSelectorAdapter
        }

        // history adapter -- now with delete support
        moodHistoryAdapter = MoodHistoryAdapter(moodHistoryList) { entryToDelete ->
            confirmAndDeleteMood(entryToDelete)
        }
        binding.moodHistoryRecycler.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = moodHistoryAdapter
        }

        binding.saveMoodBtn.setOnClickListener {
            val mood = selectedMood
            val note = binding.notesInput.text.toString().trim()
            if (mood == null) {
                Toast.makeText(requireContext(), "Please select a mood", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val entry = MoodEntity(
                moodId = mood.id,
                moodName = mood.name,
                moodEmoji = mood.emoji,
                moodColorRes = mood.colorRes,
                note = note
            )
            lifecycleScope.launch {
                AppDatabase.getDatabase(requireContext()).moodDao().insertMood(entry)
                Toast.makeText(requireContext(), "Mood saved!", Toast.LENGTH_SHORT).show()
                loadMoodHistory()
                refreshChart()
            }
            selectedMood = null
            moodSelectorAdapter.notifyDataSetChanged()
            binding.notesInput.text = null
        }

        moodRepo = MoodRepository(requireContext())
        chartController = MoodChartController(requireContext(), moodRepo)

        loadMoodHistory()
        refreshChart()
    }

    private fun confirmAndDeleteMood(entry: MoodEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete entry")
            .setMessage("Delete this mood entry?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    AppDatabase.getDatabase(requireContext()).moodDao().deleteMood(entry)
                    loadMoodHistory()
                    refreshChart()
                }
            }
            .show()
    }

    private fun loadMoodHistory() {
        lifecycleScope.launch {
            val moods = AppDatabase.getDatabase(requireContext()).moodDao().getAllMoods()
            moodHistoryList.apply {
                clear()
                addAll(moods)
            }
            moodHistoryAdapter.notifyDataSetChanged()
        }
    }

    private fun refreshChart(scrollToChartAfter: Boolean = false) {
        lifecycleScope.launch {
            val data = chartController.buildWeeklyData(days = 7, moodOptions = moodOptions)
            binding.moodChartView.render(
                lineData = data.lineData,
                xLabels = data.labels,
                moodOptions = moodOptions,
                dailyEntries = data.dailyEntries
            )

            // if requested by Dashboard quick action, scroll to chart
            if (arguments?.getBoolean("scrollToChart") == true || scrollToChartAfter) {
                binding.root.post {
                    // try to smooth scroll the parent container so the chart is visible
                    // if root is a ScrollView inside the fragment layout:
                    val chartTop = binding.moodChartView.top
                    binding.root.smoothScrollTo(0, chartTop)
                }
                // consume flag so if fragment reused it doesn't auto-scroll again
                arguments?.putBoolean("scrollToChart", false)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
