package com.example.ementalcare.ui.mood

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
import androidx.lifecycle.lifecycleScope
import com.example.ementalcare.data.AppDatabase
import com.example.ementalcare.data.MoodEntry
import kotlinx.coroutines.launch

class MoodFragment : Fragment() {

    private var _binding: FragmentMoodBinding? = null
    private val binding get() = _binding!!

    private lateinit var moodAdapter: MoodSelectorAdapter
    private var selectedMood: MoodOption? = null

    private lateinit var moodHistoryAdapter: MoodHistoryAdapter
    private var moodHistoryList: MutableList<MoodEntry> = mutableListOf()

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
        lifecycleScope.launch {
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

            lifecycleScope.launch {
                db.moodDao().insertMood(moodEntry)
                Toast.makeText(requireContext(), "Mood saved!", Toast.LENGTH_SHORT).show()
                loadMoodHistory() // Refresh mood history after saving
            }

            // Clear state
            selectedMood = null
            moodAdapter.notifyDataSetChanged()
            binding.notesInput.text = null
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}