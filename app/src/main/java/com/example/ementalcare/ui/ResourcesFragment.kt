package com.example.ementalcare.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ementalcare.R
import com.example.ementalcare.adapters.ExerciseAdapter
import com.example.ementalcare.adapters.ExerciseItem
import com.example.ementalcare.adapters.ResourcesAdapter
import com.example.ementalcare.adapters.Resource
import com.example.ementalcare.adapters.ResourceType
import com.example.ementalcare.utils.Constants
import com.example.ementalcare.utils.DataUtils
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class ResourcesFragment : Fragment() {

    private lateinit var crisisCard: MaterialCardView
    private lateinit var exercisesRecycler: RecyclerView
    private lateinit var articlesRecycler: RecyclerView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? =
        inflater.inflate(R.layout.fragment_resources, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Crisis support card → shows contact options
        crisisCard = view.findViewById(R.id.crisis_card)
        crisisCard.setOnClickListener {
            val options = arrayOf(
                "Suicide Prevention: ${Constants.SUICIDE_PREVENTION_LIFELINE}",
                "Crisis Text Line: ${Constants.CRISIS_TEXT_LINE}",
                "Emergency Services: ${Constants.EMERGENCY_SERVICES}",
                "Mental Health Line: ${Constants.MENTAL_HEALTH_CRISIS_LINE}"
            )
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Crisis Support")
                .setItems(options) { _, which ->
                    when (which) {
                        0 -> dialNumber(Constants.SUICIDE_PREVENTION_LIFELINE)
                        1 -> sendSms(Constants.CRISIS_TEXT_LINE, Constants.CRISIS_TEXT_MESSAGE)
                        2 -> dialNumber(Constants.EMERGENCY_SERVICES)
                        3 -> dialNumber(Constants.MENTAL_HEALTH_CRISIS_LINE)
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        // Horizontal breathing exercises list
        exercisesRecycler = view.findViewById(R.id.exercises_recycler)
        exercisesRecycler.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        val exerciseItems = DataUtils.getBreathingExercises().map {
            ExerciseItem(it.id, it.title, it.description, it.iconRes)
        }
        exercisesRecycler.adapter = ExerciseAdapter(exerciseItems) { exercise ->
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(exercise.title)
                .setMessage(exercise.description)
                .setPositiveButton("Close", null)
                .show()
        }

        // Vertical educational articles list
        articlesRecycler = view.findViewById(R.id.articles_recycler)
        articlesRecycler.layoutManager = LinearLayoutManager(requireContext())
        val articleResources = DataUtils.getEducationalArticles().map {
            Resource(it.id, it.title, it.description, it.iconRes, ResourceType.ARTICLE, it.content, it.url)
        }
        articlesRecycler.adapter = ResourcesAdapter(articleResources) { resource ->
            if (!resource.url.isNullOrEmpty()) {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(resource.url))) // open link
            } else {
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(resource.title)
                    .setMessage(resource.description)
                    .setPositiveButton("Close", null)
                    .show()
            }
        }
    }

    // Helper: open dialer
    private fun dialNumber(number: String) {
        startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
    }

    // Helper: open SMS
    private fun sendSms(number: String, message: String) {
        startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")).apply {
            putExtra("sms_body", message)
        })
    }
}
