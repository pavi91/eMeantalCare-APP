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
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class HabitsFragment : Fragment() {

    // ViewModel
    private val viewModel: HabitViewModel by viewModels {
        HabitViewModelFactory(
            HabitRepository(
                AppDatabase.getDatabase(requireContext()).habitDao()
            )
        )
    }

    // Views
    private lateinit var progressText: TextView       // @+id/progress_text
    private lateinit var percentageText: TextView     // @+id/percentage_text
    private lateinit var progressBar: ProgressBar     // @+id/progress_bar
    private lateinit var emptyMessage: TextView       // @+id/empty_message
    private lateinit var recycler: RecyclerView       // @+id/habits_recycler
    private lateinit var fab: FloatingActionButton    // @+id/add_habit_fab

    // Adapter
    private lateinit var adapter: HabitsAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_habits, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize views by matching IDs in fragment_habits.xml
        progressText    = view.findViewById(R.id.progress_text)
        percentageText  = view.findViewById(R.id.percentage_text)
        progressBar     = view.findViewById(R.id.progress_bar)
        emptyMessage    = view.findViewById(R.id.empty_message)
        recycler        = view.findViewById(R.id.habits_recycler)
        fab             = view.findViewById(R.id.add_habit_fab)

        // Setup RecyclerView
// inside onViewCreated, where you create the adapter:
        adapter = HabitsAdapter(
            mutableListOf(),
            onHabitToggled = { habit, isChecked ->
                viewModel.toggleHabit(
                    HabitEntity(habit.id, habit.name, habit.description, habit.iconRes, isChecked, habit.streak),
                    isChecked
                )
            },
            onHabitDeleted = { habit ->
                // Optional: show a confirmation dialog here
                viewModel.deleteHabit(
                    HabitEntity(
                        habit.id, habit.name,
                        habit.description, habit.iconRes,
                        habit.isCompleted, habit.streak
                    )
                )
            }
        )

        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter

        // Observe habits list and update UI
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.habits.collectLatest { list ->
                adapter.habits.apply {
                    clear()
                    addAll(list)
                }
                adapter.notifyDataSetChanged()

                // Update progress UI
                val total = list.size
                val done  = list.count { it.isCompleted }
                progressText.text = getString(R.string.habits_progress_text, done, total)
                val pct = if (total == 0) 0 else (done * 100 / total)
                percentageText.text = "$pct%"
                progressBar.progress = pct

                emptyMessage.isVisible = total == 0
            }
        }

        // FloatingActionButton click opens add-habit dialog
        fab.setOnClickListener { showAddHabitDialog() }
    }

    private fun showAddHabitDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_habit, null)

        val nameLayout = dialogView.findViewById<TextInputLayout>(R.id.layout_habit_name)
        val descLayout = dialogView.findViewById<TextInputLayout>(R.id.layout_habit_description)
        val nameInput  = dialogView.findViewById<TextInputEditText>(R.id.input_habit_name)
        val descInput  = dialogView.findViewById<TextInputEditText>(R.id.input_habit_description)
        val iconContainer = dialogView.findViewById<LinearLayout>(R.id.icon_picker_container)

        // Get default icons and set initial selection
        val icons = DataUtils.getDefaultHabits().map { it.iconRes }
        var selectedIconRes: Int = icons.first()

        // Dynamically populate icon picker
        iconContainer.removeAllViews()
        icons.forEach { iconRes ->
            val iv = ImageView(requireContext()).apply {
                setImageResource(iconRes)
                setPadding(16, 16, 16, 16)
                isClickable = true
                background = requireContext().getDrawable(R.drawable.icon_picker_bg)
                alpha = if (iconRes == selectedIconRes) 1f else 0.5f
                setOnClickListener {
                    // Update selection highlight
                    for (i in 0 until iconContainer.childCount) {
                        iconContainer.getChildAt(i).alpha =
                            if (iconContainer.getChildAt(i) == this) 1f else 0.5f
                    }
                    selectedIconRes = iconRes
                }
            }
            iconContainer.addView(iv)
        }

        // Build and show dialog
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
                viewModel.addHabit(name, desc, selectedIconRes)
                dialog.dismiss()
            }
            .show()
    }
}
