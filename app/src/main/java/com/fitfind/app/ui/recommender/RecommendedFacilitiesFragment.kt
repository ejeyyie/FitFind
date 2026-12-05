package com.fitfind.app.ui.recommender

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.fitfind.app.R
import com.fitfind.app.api.RetrofitClient
import com.fitfind.app.databinding.FragmentRecommenderFacilitiesBinding
import com.fitfind.app.models.FacilityRecommendation
import com.fitfind.app.models.FacilityRecommenderRequest
import kotlinx.coroutines.launch
import kotlin.collections.forEachIndexed
import com.fitfind.app.utils.TextUtils
class RecommendedFacilitiesFragment : Fragment() {
    private var _binding: FragmentRecommenderFacilitiesBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRecommenderFacilitiesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Back button
        binding.btnBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        // unpacking the bundle we sent
        val sport = arguments?.getString("sport") ?: ""
        val time  = arguments?.getString("time")  ?: ""
        val lat   = arguments?.getDouble("latitude")   ?: 14.4081
        val lng   = arguments?.getDouble("longitude")   ?: 121.0415
        val maxDistance = arguments?.getDouble("maxDistance")   ?: 1.0
        fetchRecommendations(sport, time, lat, lng, maxDistance)

    }
    private fun fetchRecommendations(sport: String, time: String, lat: Double, lng: Double, maxDistance: Double) {
        showLoadingState()
        lifecycleScope.launch {
            try {
                val request = FacilityRecommenderRequest(sport, time, lat, lng, maxDistance)
                Log.d("FITFIND", "Sending request: $request")

                val response = RetrofitClient.api.recommendFacilities(request)
                Log.d("FITFIND", "Response code: ${response.code()}")
                Log.d("FITFIND", "Response body: ${response.body()}")

                if (!isAdded) return@launch  // user already navigated away

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    if (body.success) {
                        displayFacilities(body.recommendations)
                    } else {
                        showError("No recommendations found.")
                    }
                } else {
                    showError("Failed to get recommendations. Code: ${response.code()}")
                }
            } catch (e: Exception) {
                Log.d("FITFIND", "Error: ${e.message}")
                if (isAdded) {
                    showError("Network error: ${e.message}")
                }
            }
        }
    }

    private fun showLoadingState() {
        if (!isAdded || _binding == null) return
        val container = binding.facilitiesResultContainer
        container.removeAllViews()

        val tv = TextView(requireContext()).apply {
            text     = "Finding facilities... Please wait"
            textSize = 14f
            setTextColor(0xFF8A9BAD.toInt())
            setPadding(32, 48, 32, 48)
            gravity  = android.view.Gravity.CENTER
        }
        container.addView(tv)
    }

    private fun showError(message: String) {
        if (!isAdded || _binding == null) return
        val container = binding.facilitiesResultContainer
        container.removeAllViews()

        val tv = TextView(requireContext()).apply {
            text     = "No sport facilities found nearby! Try increasing your max distance or choose a different time!"
            textSize = 14f
            setTextColor(0xFFE53935.toInt())
            setPadding(32, 48, 32, 48)
            gravity  = android.view.Gravity.CENTER
        }
        container.addView(tv)
    }
    private fun displayFacilities(recommendations: List<FacilityRecommendation>) {
        if (!isAdded || _binding == null) return
        val container = binding.facilitiesResultContainer
        container.removeAllViews()

        // show a message if no facilities matched
        if (recommendations.isEmpty()) {
            val tv = TextView(requireContext()).apply {
                text     = "No sport facilities found nearby! Try increasing your max distance or choose a different time!"
                textSize = 14f
                setTextColor(0xFF8A9BAD.toInt())
                setPadding(32, 48, 32, 48)
                gravity  = android.view.Gravity.CENTER
            }
            container.addView(tv)
            return
        }

        recommendations.forEachIndexed { index, recommendation ->
            val itemView = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_recommended_facility, container, false)

            // facility details binding
            itemView.findViewById<TextView>(R.id.tvFacilityName).text     = recommendation.facility.name
            itemView.findViewById<TextView>(R.id.tvFacilityLocation).text = recommendation.facility.address
            itemView.findViewById<TextView>(R.id.tvFacilityDistance).text = "- ${"%.1f".format(recommendation.distance)} km"
            itemView.findViewById<TextView>(R.id.tvFacilitySports).text   = "Available sports: ${recommendation.facility.sport_type.joinToString(", ")}"
            itemView.findViewById<TextView>(R.id.tvFacilityHours).text    = "Open: " + TextUtils.getTodayHoursText(recommendation.facility)

            // clicking one of the cards -> go to facdeetsfrag
            itemView.setOnClickListener {
                val bundle = Bundle().apply {
                    putParcelable("recommendation", recommendation)
                }
                findNavController().navigate(R.id.facilityDetailFragment, bundle)
            }

            container.addView(itemView)

            // divider between items
            if (index < recommendations.size - 1) {
                val divider = View(requireContext()).apply {
                    layoutParams = ViewGroup.MarginLayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 2
                    ).also { it.setMargins(16, 0, 16, 0) }
                    setBackgroundColor(0xFFF0F4F7.toInt())
                }
                container.addView(divider)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}