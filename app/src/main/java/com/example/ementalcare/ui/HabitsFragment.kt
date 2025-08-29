package com.example.ementalcare.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ementalcare.R
import com.example.ementalcare.adapters.Habit
import com.example.ementalcare.adapters.HabitsAdapter
import com.example.ementalcare.data.AppDatabase
import com.example.ementalcare.data.habit.HabitEntity
import com.example.ementalcare.data.habit.HabitRepository
import com.example.ementalcare.utils.DataUtils
import com.example.ementalcare.viewmodel.HabitViewModel
import com.example.ementalcare.viewmodel.HabitViewModelFactory
import com.example.ementalcare.sync.SyncManager
import com.example.ementalcare.sync.SyncStatus
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.UUID

// Fragment (inheritance) showing and managing habits.
// OOP: uses composition (viewModel, repository, adapter), encapsulation (private members), and lifecycle-aware operations.
class HabitsFragment : Fragment() {

    // ViewModel (provided by factory) - demonstrates dependency injection via factory
    private val viewModel: HabitViewModel by viewModels {
        HabitViewModelFactory(
            HabitRepository(
                AppDatabase.getDatabase(requireContext()).habitDao()
            )
        )
    }

    // UI elements (encapsulated)
    private lateinit var progressText: TextView
    private lateinit var percentageText: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var emptyMessage: TextView
    private lateinit var recycler: RecyclerView
    private lateinit var fab: FloatingActionButton

    // Optional sync UI (nullable)
    private var syncStatusText: TextView? = null
    private var lastSyncText: TextView? = null
    private var pendingSyncText: TextView? = null

    // Adapter held as composition
    private lateinit var adapter: HabitsAdapter

    // Optional SyncManager reference (composition with sync component)
    private var syncManager: SyncManager? = null

    // Inflate layout
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_habits, container, false)

    // Bind views, init adapters and observers
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Obtain SyncManager from hosting Activity (loose coupling)
        syncManager = (activity as? MainActivity)?.getSyncManager()

        // Bind required views
        progressText    = view.findViewById(R.id.progress_text)
        percentageText  = view.findViewById(R.id.percentage_text)
        progressBar     = view.findViewById(R.id.progress_bar)
        emptyMessage    = view.findViewById(R.id.empty_message)
        recycler        = view.findViewById(R.id.habits_recycler)
        fab             = view.findViewById(R.id.add_habit_fab)

        // Bind optional sync views
        syncStatusText  = view.findViewById(R.id.sync_status_text)
        lastSyncText    = view.findViewById(R.id.last_sync_text)
        pendingSyncText = view.findViewById(R.id.pending_sync_text)

        setupViews()         // configure RecyclerView & FAB
        observeSyncStatus()  // observe sync state if available
        loadHabits()         // subscribe to habits stream
    }

    // Initialize adapter, recycler layout and FAB click handler
    private fun setupViews() {
        adapter = HabitsAdapter(
            mutableListOf(),
            onHabitToggled = { habit, isChecked ->
                toggleHabitWithOfflineSync(habit, isChecked) // handle toggle with offline-first sync
            },
            onHabitDeleted = { habit ->
                confirmAndDeleteHabit(habit) // confirm before delete
            }
        )

        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter

        // Add new habit
        fab.setOnClickListener { showAddHabitDialog() }
    }

    // Toggle habit state and persist via SyncManager if available (shows composition & fallback)
    private fun toggleHabitWithOfflineSync(habit: Habit, isChecked: Boolean) {
        val habitEntity = HabitEntity(
            id = habit.id,
            supabaseId = habit.supabaseId,
            name = habit.name,
            description = habit.description,
            iconRes = habit.iconRes,
            isCompleted = isChecked,
            streak = if (isChecked) habit.streak + 1 else maxOf(0, habit.streak - 1),
            timestamp = System.currentTimeMillis()
        )

        lifecycleScope.launch {
            try {
                syncManager?.let { sync ->
                    sync.updateHabitOffline(habitEntity) // enqueue for sync
                    Toast.makeText(requireContext(), "Habit updated! ✓", Toast.LENGTH_SHORT).show()
                } ?: run {
                    viewModel.toggleHabit(habitEntity, isChecked) // direct update if no sync manager
                    Toast.makeText(requireContext(), "Habit updated locally", Toast.LENGTH_SHORT).show()
                }

                loadHabits()
                showPendingSyncCount()

            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Failed to update habit: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Show confirmation dialog before deleting a habit (encapsulation of UI flow)
    private fun confirmAndDeleteHabit(habit: Habit) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete Habit")
            .setMessage("Are you sure you want to delete \"${habit.name}\"?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                deleteHabitWithOfflineSync(habit) // delegate actual deletion
            }
            .show()
    }

    // Delete habit either via SyncManager (offline queue) or directly from DB (fallback)
    private fun deleteHabitWithOfflineSync(habit: Habit) {
        lifecycleScope.launch {
            try {
                syncManager?.let { sync ->
                    val supabaseId = habit.supabaseId
                    if (supabaseId != null) {
                        sync.deleteHabitOffline(supabaseId) // enqueue delete
                    } else {
                        val habitEntity = HabitEntity(
                            id = habit.id,
                            supabaseId = habit.supabaseId,
                            name = habit.name,
                            description = habit.description,
                            iconRes = habit.iconRes,
                            isCompleted = habit.isCompleted,
                            streak = habit.streak,
                            timestamp = System.currentTimeMillis()
                        )
                        AppDatabase.getDatabase(requireContext()).habitDao().deleteHabit(habitEntity) // direct DB delete
                    }
                } ?: run {
                    // fallback: ask ViewModel to delete
                    val habitEntity = HabitEntity(
                        id = habit.id,
                        supabaseId = habit.supabaseId,
                        name = habit.name,
                        description = habit.description,
                        iconRes = habit.iconRes,
                        isCompleted = habit.isCompleted,
                        streak = habit.streak,
                        timestamp = System.currentTimeMillis()
                    )
                    viewModel.deleteHabit(habitEntity)
                }

                loadHabits()
                showPendingSyncCount()
                Toast.makeText(requireContext(), "Habit deleted", Toast.LENGTH_SHORT).show()

            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Failed to delete habit: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Subscribe to ViewModel's habits flow and update adapter + progress UI
    private fun loadHabits() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.habits.collectLatest { habitEntities ->
                val habits = habitEntities.map { entity ->
                    Habit(
                        id = entity.id,
                        supabaseId = entity.supabaseId,
                        name = entity.name,
                        description = entity.description,
                        iconRes = entity.iconRes,
                        isCompleted = entity.isCompleted,
                        streak = entity.streak
                    )
                }

                adapter.habits.apply {
                    clear()
                    addAll(habits)
                }
                adapter.notifyDataSetChanged()

                // update progress UI
                val total = habits.size
                val done  = habits.count { it.isCompleted }
                progressText.text = getString(R.string.habits_progress_text, done, total)
                val pct = if (total == 0) 0 else (done * 100 / total)
                percentageText.text = "$pct%"
                progressBar.progress = pct

                emptyMessage.isVisible = total == 0

                showPendingSyncCount()
            }
        }
    }

    // Observe SyncManager state flows and update sync UI (composition + reactive updates)
    private fun observeSyncStatus() {
        syncManager?.let { sync ->
            lifecycleScope.launch {
                sync.syncStatus.collect { status ->
                    updateSyncUI(status) // update sync status text
                }
            }

            lifecycleScope.launch {
                sync.lastSyncTime.collect { lastSync ->
                    updateLastSyncTime(lastSync) // display last sync time
                }
            }
        }
    }

    // Map SyncStatus to UI presentation (small helper)
    private fun updateSyncUI(status: SyncStatus) {
        when (status) {
            SyncStatus.SYNCING -> {
                syncStatusText?.apply {
                    visibility = View.VISIBLE
                    text = "Syncing habits..."
                    setTextColor(resources.getColor(R.color.blue_500, null))
                }
            }
            SyncStatus.SUCCESS -> {
                syncStatusText?.apply {
                    visibility = View.VISIBLE
                    text = "✓ Synced"
                    setTextColor(resources.getColor(R.color.green_500, null))
                }
                syncStatusText?.postDelayed({
                    syncStatusText?.visibility = View.GONE
                }, 2000)
            }
            SyncStatus.ERROR -> {
                syncStatusText?.apply {
                    visibility = View.VISIBLE
                    text = "⚠ Sync failed - will retry"
                    setTextColor(resources.getColor(R.color.red_500, null))
                }
            }
            SyncStatus.IDLE -> {
                syncStatusText?.visibility = View.GONE
            }
        }
    }

    // Convert epoch to "minutes ago" and show it
    private fun updateLastSyncTime(lastSync: Long?) {
        lastSync?.let {
            val timeAgo = (System.currentTimeMillis() - it) / 1000 / 60
            lastSyncText?.apply {
                visibility = View.VISIBLE
                text = "Last sync: ${timeAgo}m ago"
            }
        }
    }

    // Query SyncManager for pending action count and show badge/text
    private fun showPendingSyncCount() {
        lifecycleScope.launch {
            syncManager?.let { sync ->
                val pendingCount = sync.getPendingActionsCount()
                pendingSyncText?.apply {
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

    // Show dialog to add a new habit; builds UI dynamically (encapsulation of creation flow)
    private fun showAddHabitDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_habit, null)

        val nameLayout = dialogView.findViewById<TextInputLayout>(R.id.layout_habit_name)
        val descLayout = dialogView.findViewById<TextInputLayout>(R.id.layout_habit_description)
        val nameInput  = dialogView.findViewById<TextInputEditText>(R.id.input_habit_name)
        val descInput  = dialogView.findViewById<TextInputEditText>(R.id.input_habit_description)
        val iconContainer = dialogView.findViewById<LinearLayout>(R.id.icon_picker_container)

        // default icons and selection state
        val icons = DataUtils.getDefaultHabits().map { it.iconRes }
        var selectedIconRes: Int = icons.first()

        // populate icon picker dynamically
        iconContainer.removeAllViews()
        icons.forEach { iconRes ->
            val iv = ImageView(requireContext()).apply {
                setImageResource(iconRes)
                setPadding(16, 16, 16, 16)
                isClickable = true
                background = requireContext().getDrawable(R.drawable.icon_picker_bg)
                alpha = if (iconRes == selectedIconRes) 1f else 0.5f
                setOnClickListener {
                    for (i in 0 until iconContainer.childCount) {
                        iconContainer.getChildAt(i).alpha =
                            if (iconContainer.getChildAt(i) == this) 1f else 0.5f
                    }
                    selectedIconRes = iconRes
                }
            }
            iconContainer.addView(iv)
        }

        // Build and show the dialog; on Save -> persist via offline-first method
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Add New Habit")
            .setView(dialogView)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { dialog, _ ->
                val name = nameInput.text.toString().trim()
                val desc = descInput.text.toString().trim()
                if (name.isEmpty()) {
                    nameLayout.error = "Name required"
                    return@setPositiveButton
                }

                saveHabitWithOfflineSync(name, desc, selectedIconRes)
                dialog.dismiss()
            }
            .show()
    }

    // Create HabitEntity and save via SyncManager or fallback to ViewModel (offline-first)
    private fun saveHabitWithOfflineSync(name: String, description: String, iconRes: Int) {
        val supabaseId = UUID.randomUUID().toString()

        val habitEntity = HabitEntity(
            id = 0,
            supabaseId = supabaseId,
            name = name,
            description = description,
            iconRes = iconRes,
            isCompleted = false,
            streak = 0,
            timestamp = System.currentTimeMillis()
        )

        lifecycleScope.launch {
            try {
                syncManager?.let { sync ->
                    sync.saveHabitOffline(habitEntity)
                    Toast.makeText(requireContext(), "Habit saved! ✓", Toast.LENGTH_SHORT).show()
                } ?: run {
                    viewModel.addHabit(habitEntity)
                    Toast.makeText(requireContext(), "Habit saved locally", Toast.LENGTH_SHORT).show()
                }

                loadHabits()
                showPendingSyncCount()

            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Failed to save habit: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
