package com.fitfind.app.ui.recommender

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.fitfind.app.R
import com.fitfind.app.api.RetrofitClient
import com.fitfind.app.databinding.FragmentRecommenderBinding
import com.fitfind.app.models.Facility
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.launch

// TODO - make the initial spinner text "select a ___"

class RecommenderFragment : Fragment() {

    private var _binding: FragmentRecommenderBinding? = null
    private val binding get() = _binding!!

    private val sports = listOf(
        "Select a sport",
        "Badminton", "Basketball", "Billiards",
        "Bowling", "Football", "Pickleball",
        "Tennis", "Volleyball"
    )
    private val hours = listOf(
        "Select a time",
        "1:00", "2:00", "3:00", "4:00", "5:00", "6:00",
        "7:00", "8:00", "9:00", "10:00", "11:00", "12:00"
    )
    private val periods = listOf(
        "Select a period",
        "AM", "PM"
    )
    private var selectedDistance = 0.0
    private var passedLat: Double = -1.0
    private var passedLng: Double = -1.0

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRecommenderBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        passedLat = arguments?.getDouble("customLat", -1.0) ?: -1.0
        passedLng = arguments?.getDouble("customLng", -1.0) ?: -1.0

        val sportAdapter = ArrayAdapter(
            requireContext(),
            R.layout.item_spinner_selected,
            sports
        )
        sportAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerSport.adapter = sportAdapter

        // Hour spinner
        val hourAdapter = ArrayAdapter(
            requireContext(),
            R.layout.item_spinner_selected,
            hours
        )
        hourAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerHour.adapter = hourAdapter

        // Period spinner
        val periodAdapter = ArrayAdapter(
            requireContext(),
            R.layout.item_spinner_selected,
            periods
        )
        periodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerPeriod.adapter = periodAdapter

        // back
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        // filter
        binding.tvClearFilter.setOnClickListener {
            binding.spinnerSport.setSelection(0)
            binding.spinnerHour.setSelection(0)
            binding.spinnerPeriod.setSelection(0)
            selectedDistance = 0.0
            setActiveDistanceButton(null)
        }

        // distance button
        binding.btn1km.setOnClickListener  { selectedDistance = 1.0;  setActiveDistanceButton(binding.btn1km)  }
        binding.btn5km.setOnClickListener  { selectedDistance = 5.0;  setActiveDistanceButton(binding.btn5km)  }
        binding.btn10km.setOnClickListener { selectedDistance = 10.0; setActiveDistanceButton(binding.btn10km) }

        // find facilities!!
        binding.btnFindFacilities.setOnClickListener {
            val sport  = binding.spinnerSport.selectedItem.toString()
            val hour   = binding.spinnerHour.selectedItem.toString()
            val period = binding.spinnerPeriod.selectedItem.toString()
            val time   = "$hour $period"

            if (sport == "Select a sport") {
                Toast.makeText(requireContext(), "Please select a sport", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (hour == "Select a time" || period == "Select a period") {
                Toast.makeText(requireContext(), "Please select a time", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (selectedDistance == 0.0) {
                Toast.makeText(requireContext(), "Please select a max distance", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val hasPermission = ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasPermission) {
                requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 1001)
                return@setOnClickListener
            }

            // user used custom location
            if (passedLat != -1.0 && passedLng != -1.0) {
                Log.d("FITFIND", "Using custom pinned location: lat=$passedLat, lng=$passedLng")
                val bundle = Bundle().apply {
                    putString("sport", sport)
                    putString("time",  time)
                    putDouble("latitude",    passedLat)
                    putDouble("longitude",   passedLng)
                    putDouble("maxDistance", selectedDistance)
                }
                findNavController().navigate(R.id.recommendedFacilitiesFragment, bundle)
            } else {
                // user didn't used custom locaton and just its current location
                val locationClient = LocationServices.getFusedLocationProviderClient(requireActivity())
                locationClient.lastLocation.addOnSuccessListener { location ->
                    val lat = location?.latitude  ?: 14.4081
                    val lng = location?.longitude ?: 121.0415

                    val bundle = Bundle().apply {
                        putString("sport", sport)
                        putString("time",  time)
                        putDouble("latitude",    lat)
                        putDouble("longitude",   lng)
                        putDouble("maxDistance", selectedDistance)
                        Log.d("FITFIND", "Bundle: sport=$sport, time=$time, lat=$lat, lng=$lng, distance=$selectedDistance")
                    }
                    findNavController().navigate(R.id.recommendedFacilitiesFragment, bundle)
                }
            }
        }
    }

    fun setActiveDistanceButton(active: com.google.android.material.button.MaterialButton?) {
        listOf(binding.btn1km, binding.btn5km, binding.btn10km).forEach { btn ->
            btn.setBackgroundColor(android.graphics.Color.WHITE)
            btn.setTextColor(android.graphics.Color.parseColor("#2BBFB3"))
        }
        active?.setBackgroundColor(android.graphics.Color.parseColor("#2BBFB3"))
        active?.setTextColor(android.graphics.Color.WHITE)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        if (requestCode == 1001 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(requireContext(), "Location granted! Please press Find Facilities again.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}