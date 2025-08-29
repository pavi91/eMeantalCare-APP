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
import com.example.ementalcare.sync.SyncManager
import com.example.ementalcare.sync.SyncStatus
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.util.*

class MoodFragment : Fragment() {

    private var _binding: FragmentMoodBinding? = null
    private val binding get() = _binding!!

    private lateinit var moodSelectorAdapter: MoodSelectorAdapter
    private var selectedMood: MoodOption? = null

    private lateinit var moodHistoryAdapter: MoodHistoryAdapter
    private val moodHistoryList = mutableListOf<MoodEntity>()

    private lateinit var moodRepo: MoodRepository
    private lateinit var chartController: MoodChartController

    private var syncManager: SyncManager? = null

    // Available moods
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

        syncManager = (activity as? MainActivity)?.getSyncManager() // Get sync manager from activity

        setupViews()
        observeSyncStatus()

        moodRepo = MoodRepository(requireContext())
        chartController = MoodChartController(requireContext(), moodRepo)

        loadMoodHistory()
        refreshChart()
    }

    private fun setupViews() {
        // Mood selector grid
        moodSelectorAdapter = MoodSelectorAdapter(moodOptions) { selectedMood = it }
        binding.moodSelector.apply {
            layoutManager = GridLayoutManager(requireContext(), 3)
            adapter = moodSelectorAdapter
        }

        // Mood history list
        moodHistoryAdapter = MoodHistoryAdapter(moodHistoryList) { entryToDelete ->
            confirmAndDeleteMood(entryToDelete)
        }
        binding.moodHistoryRecycler.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = moodHistoryAdapter
        }

        // Save button
        binding.saveMoodBtn.setOnClickListener {
            saveMoodWithOfflineSync()
        }
    }

    // Save mood locally + queue sync
    private fun saveMoodWithOfflineSync() {
        val mood = selectedMood
        val note = binding.notesInput.text.toString().trim()

        if (mood == null) {
            Toast.makeText(requireContext(), "Please select a mood", Toast.LENGTH_SHORT).show()
            return
        }

        val supabaseId = UUID.randomUUID().toString()

        val entry = MoodEntity(
            id = 0,
            supabaseId = supabaseId,
            moodId = mood.id,
            moodName = mood.name,
            moodEmoji = mood.emoji,
            moodColorRes = mood.colorRes,
            note = note,
            timestamp = System.currentTimeMillis()
        )

        lifecycleScope.launch {
            try {
                syncManager?.let { sync ->
                    sync.saveMoodOffline(entry) // Save for later sync
                    Toast.makeText(requireContext(), "Mood saved! ✓", Toast.LENGTH_SHORT).show()
                } ?: run {
                    // Fallback: local DB only
                    AppDatabase.getDatabase(requireContext()).moodDao().insertMood(entry)
                    Toast.makeText(requireContext(), "Mood saved locally", Toast.LENGTH_SHORT).show()
                }

                // Reset UI + refresh data
                selectedMood = null
                moodSelectorAdapter.notifyDataSetChanged()
                binding.notesInput.text = null
                loadMoodHistory()
                refreshChart()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Failed to save mood: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Ask before deleting mood
    private fun confirmAndDeleteMood(entry: MoodEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete entry")
            .setMessage("Delete this mood entry?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    try {
                        syncManager?.let { sync ->
                            entry.supabaseId?.let { sync.deleteMoodOffline(it) }
                                ?: AppDatabase.getDatabase(requireContext()).moodDao().deleteMood(entry)
                        } ?: run {
                            AppDatabase.getDatabase(requireContext()).moodDao().deleteMood(entry)
                        }

                        loadMoodHistory()
                        refreshChart()
                        Toast.makeText(requireContext(), "Mood deleted", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(requireContext(), "Failed to delete mood: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
            .show()
    }

    // Observe sync state & last sync time
    private fun observeSyncStatus() {
        syncManager?.let { sync ->
            lifecycleScope.launch {
                sync.syncStatus.collect { updateSyncUI(it) }
            }
            lifecycleScope.launch {
                sync.lastSyncTime.collect { updateLastSyncTime(it) }
            }
        }
    }

    // Show sync progress messages
    private fun updateSyncUI(status: SyncStatus) {
        when (status) {
            SyncStatus.SYNCING -> binding.syncStatusText?.apply {
                visibility = View.VISIBLE
                text = "Syncing mood data..."
                setTextColor(resources.getColor(R.color.blue_500, null))
            }
            SyncStatus.SUCCESS -> binding.syncStatusText?.apply {
                visibility = View.VISIBLE
                text = "✓ Synced"
                setTextColor(resources.getColor(R.color.green_500, null))
                postDelayed({ visibility = View.GONE }, 2000)
            }
            SyncStatus.ERROR -> binding.syncStatusText?.apply {
                visibility = View.VISIBLE
                text = "⚠ Sync failed - will retry"
                setTextColor(resources.getColor(R.color.red_500, null))
            }
            SyncStatus.IDLE -> binding.syncStatusText?.visibility = View.GONE
        }
    }

    // Show last sync time in minutes
    private fun updateLastSyncTime(lastSync: Long?) {
        lastSync?.let {
            val timeAgo = (System.currentTimeMillis() - it) / 1000 / 60
            binding.lastSyncText?.apply {
                visibility = View.VISIBLE
                text = "Last sync: ${timeAgo}m ago"
            }
        }
    }

    // Load mood history from DB
    private fun loadMoodHistory() {
        lifecycleScope.launch {
            val moods = AppDatabase.getDatabase(requireContext()).moodDao().getAllMoods()
            moodHistoryList.apply {
                clear()
                addAll(moods)
            }
            moodHistoryAdapter.notifyDataSetChanged()
            showPendingSyncCount()
        }
    }

    // Show number of unsynced items
    private fun showPendingSyncCount() {
        lifecycleScope.launch {
            syncManager?.let { sync ->
                val pendingCount = sync.getPendingActionsCount()
                binding.pendingSyncText?.apply {
                    if (pendingCount > 0) {
                        visibility = View.VISIBLE
                        text = "$pendingCount items waiting to sync"
                        setTextColor(resources.getColor(R.color.warning, null))
                    } else {
                        visibility = View.GONE
                    }
                }
            }
        }
    }

    // Update mood chart
    private fun refreshChart(scrollToChartAfter: Boolean = false) {
        lifecycleScope.launch {
            val data = chartController.buildWeeklyData(days = 7, moodOptions = moodOptions)
            binding.moodChartView.render(
                lineData = data.lineData,
                xLabels = data.labels,
                moodOptions = moodOptions,
                dailyEntries = data.dailyEntries
            )

            // Auto-scroll to chart if requested
            if (arguments?.getBoolean("scrollToChart") == true || scrollToChartAfter) {
                binding.root.post {
                    binding.root.smoothScrollTo(0, binding.moodChartView.top)
                }
                arguments?.putBoolean("scrollToChart", false)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
