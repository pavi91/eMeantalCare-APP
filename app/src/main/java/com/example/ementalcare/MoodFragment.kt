package com.example.ementalcare

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ementalcare.models.MoodOption
import com.example.ementalcare.adapters.MoodSelectorAdapter
import com.example.ementalcare.adapters.MoodHistoryAdapter
import com.example.ementalcare.databinding.FragmentMoodBinding
import com.example.ementalcare.R
import kotlinx.coroutines.launch
import com.example.ementalcare.data.AppDatabase
import com.example.ementalcare.data.MoodEntry
import com.example.ementalcare.data.MoodRepository
import com.example.ementalcare.viewmodel.MoodChartController
import androidx.lifecycle.lifecycleScope

/**
 * MoodFragment - view-only responsibilities:
 * - handles UI lifecycle
 * - delegates chart/data preparation to MoodChartController and MoodRepository
 * - renders via MoodChartView
 *
 * Assumes MoodChartView and MoodChartController are in the same package:
 * com.example.ementalcare.ui.mood
 */
class MoodFragment : Fragment() {

    private var _binding: FragmentMoodBinding? = null
    private val binding get() = _binding!!

    private lateinit var moodAdapter: MoodSelectorAdapter
    private var selectedMood: MoodOption? = null

    private lateinit var moodHistoryAdapter: MoodHistoryAdapter
    private var moodHistoryList: MutableList<MoodEntry> = mutableListOf()

    // chart-related
    private lateinit var chartView: MoodChartView
    private lateinit var repo: MoodRepository
    private lateinit var controller: MoodChartController

    private val moodOptions = listOf(
        MoodOption(1, "Happy", "😄", R.color.green_500),
        MoodOption(2, "Sad", "😢", R.color.blue_500),
        MoodOption(3, "Angry", "😡", R.color.red_500),
        MoodOption(4, "Excited", "🤩", R.color.yellow_500),
        MoodOption(5, "Tired", "😴", R.color.gray_500),
        MoodOption(6, "Anxious", "😰", R.color.purple_500),
        MoodOption(7, "Confident", "😎", R.color.teal_500)
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMoodBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupMoodSelector()
        setupSaveButton()
        setupMoodHistoryRecycler()
        loadMoodHistory()

        // initialize chart components (assumes the custom view exists in layout with this id)
        chartView = binding.root.findViewById(R.id.mood_chart_view)
        repo = MoodRepository(requireContext())
        controller = MoodChartController(requireContext(), repo)

        // build and render the chart initially
        refreshChart()
    }

    private fun setupMoodSelector() {
        moodAdapter = MoodSelectorAdapter(moodOptions) { mood ->
            selectedMood = mood
        }

        binding.moodSelector.apply {
            layoutManager = GridLayoutManager(requireContext(), 3)
            adapter = moodAdapter
        }
    }

    private fun setupMoodHistoryRecycler() {
        moodHistoryAdapter = MoodHistoryAdapter(moodHistoryList)
        binding.moodHistoryRecycler.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = moodHistoryAdapter
        }
    }

    private fun loadMoodHistory() {
        val db = AppDatabase.getDatabase(requireContext())
        viewLifecycleOwner.lifecycleScope.launch {
            val moods = db.moodDao().getAllMoods()
            moodHistoryList.clear()
            moodHistoryList.addAll(moods)
            moodHistoryAdapter.notifyDataSetChanged()
        }
    }

    private fun setupSaveButton() {
        binding.saveMoodBtn.setOnClickListener {
            val mood = selectedMood
            val note = binding.notesInput.text.toString().trim()

            if (mood == null) {
                Toast.makeText(requireContext(), "Please select a mood", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val db = AppDatabase.getDatabase(requireContext())
            val moodEntry = MoodEntry(
                moodId = mood.id,
                moodName = mood.name,
                moodEmoji = mood.emoji,
                moodColorRes = mood.colorRes,
                note = note
            )

            viewLifecycleOwner.lifecycleScope.launch {
                db.moodDao().insertMood(moodEntry)
                Toast.makeText(requireContext(), "Mood saved!", Toast.LENGTH_SHORT).show()
                loadMoodHistory() // Refresh mood history after saving
                refreshChart()    // Refresh the weekly chart after saving
            }

            // Clear state
            selectedMood = null
            moodAdapter.notifyDataSetChanged()
            binding.notesInput.text = null
        }
    }

    /**
     * Ask the controller to build LineData + labels and render via the chart view.
     * Uses viewLifecycleOwner.lifecycleScope to remain lifecycle-safe.
     */
    private fun refreshChart() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // buildWeeklyData is suspend and now returns ChartData
                val chartData = controller.buildWeeklyData(days = 7, moodOptions = moodOptions)
                // pass the dailyEntries list so the marker shows details
                chartView.render(chartData.lineData, chartData.labels, moodOptions, chartData.dailyEntries)
            } catch (t: Throwable) {
                t.printStackTrace()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
