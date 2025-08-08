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
import com.example.ementalcare.databinding.FragmentMoodBinding
import com.example.ementalcare.data.AppDatabase
import com.example.ementalcare.data.mood.MoodEntry
import com.example.ementalcare.data.mood.MoodRepository
import com.example.ementalcare.models.MoodOption
import com.example.ementalcare.viewmodel.MoodChartController
import kotlinx.coroutines.launch

class MoodFragment : Fragment() {

    private var _binding: FragmentMoodBinding? = null
    private val binding get() = _binding!!

    private lateinit var moodAdapter: MoodSelectorAdapter
    private var selectedMood: MoodOption? = null

    private lateinit var moodHistoryAdapter: MoodHistoryAdapter
    private val moodHistoryList = mutableListOf<MoodEntry>()

    private lateinit var chartView: MoodChartView
    private lateinit var repo: MoodRepository
    private lateinit var controller: MoodChartController

    private val moodOptions = listOf(
        MoodOption(1, "Happy",   "😄", R.color.green_500),
        MoodOption(2, "Sad",     "😢", R.color.blue_500),
        MoodOption(3, "Angry",   "😡", R.color.red_500),
        MoodOption(4, "Excited", "🤩", R.color.yellow_500),
        MoodOption(5, "Tired",   "😴", R.color.gray_500),
        MoodOption(6, "Anxious", "😰", R.color.purple_500),
        MoodOption(7, "Confident","😎", R.color.teal_500)
    )

    // Fixed Mon→Sun labels
    private val xLabels = listOf("Mon","Tue","Wed","Thu","Fri","Sat","Sun")

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = FragmentMoodBinding.inflate(inflater, container, false)
        .also { _binding = it }
        .root

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Setup recyclers
        moodAdapter = MoodSelectorAdapter(moodOptions) { selectedMood = it }
        binding.moodSelector.apply {
            layoutManager = GridLayoutManager(requireContext(), 3)
            adapter = moodAdapter
        }

        moodHistoryAdapter = MoodHistoryAdapter(moodHistoryList)
        binding.moodHistoryRecycler.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = moodHistoryAdapter
        }

        // Save button
        binding.saveMoodBtn.setOnClickListener {
            val mood = selectedMood
            val note = binding.notesInput.text.toString().trim()
            if (mood == null) {
                Toast.makeText(requireContext(), "Please select a mood", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val entry = MoodEntry(
                moodId = mood.id,
                moodName = mood.name,
                moodEmoji = mood.emoji,
                moodColorRes = mood.colorRes,
                note = note
            )
            viewLifecycleOwner.lifecycleScope.launch {
                AppDatabase.getDatabase(requireContext())
                    .moodDao().insertMood(entry)
                Toast.makeText(requireContext(), "Mood saved!", Toast.LENGTH_SHORT).show()
                loadMoodHistory()
                refreshChart()
            }
            selectedMood = null
            moodAdapter.notifyDataSetChanged()
            binding.notesInput.text = null
        }

        // Chart setup
        chartView = binding.moodChartView
        repo = MoodRepository(requireContext())
        controller = MoodChartController(requireContext(), repo)

        loadMoodHistory()
        refreshChart()
    }

    private fun loadMoodHistory() {
        viewLifecycleOwner.lifecycleScope.launch {
            val moods = AppDatabase.getDatabase(requireContext())
                .moodDao().getAllMoods()
            moodHistoryList.apply {
                clear()
                addAll(moods)
            }
            moodHistoryAdapter.notifyDataSetChanged()
        }
    }

    private fun refreshChart() {
        viewLifecycleOwner.lifecycleScope.launch {
            val data = controller.buildWeeklyData(days = 7, moodOptions = moodOptions)
            // simplified render: no marker, just data + labels
            chartView.render(
                lineData   = data.lineData,
                xLabels    = xLabels,
                moodOptions = moodOptions
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
