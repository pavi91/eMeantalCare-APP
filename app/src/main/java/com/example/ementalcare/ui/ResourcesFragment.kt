package com.example.ementalcare.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ementalcare.R

class ResourcesFragment : Fragment() {

    private lateinit var articlesRecycler: RecyclerView
    private lateinit var exercisesRecycler: RecyclerView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_resources, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        setupArticlesRecycler()
        setupExercisesRecycler()
    }

    private fun initViews(view: View) {
        articlesRecycler = view.findViewById(R.id.articles_recycler)
        exercisesRecycler = view.findViewById(R.id.exercises_recycler)
    }

    private fun setupArticlesRecycler() {
        articlesRecycler.layoutManager = LinearLayoutManager(context)
        // TODO: Setup articles adapter
    }

    private fun setupExercisesRecycler() {
        exercisesRecycler.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
        // TODO: Setup exercises adapter
    }
}

