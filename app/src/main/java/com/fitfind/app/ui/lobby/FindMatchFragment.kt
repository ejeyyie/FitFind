package com.fitfind.app.ui.lobby

import android.Manifest
import com.fitfind.app.R
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.fitfind.app.api.RetrofitClient
import com.fitfind.app.databinding.FragmentFindMatchBinding
import com.fitfind.app.utils.SessionManager
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModelProvider
import com.fitfind.app.ui.LocationViewModel

// TODO - make the initial spinner text "select a ___"

class FindMatchFragment : Fragment() {

    private var _binding: FragmentFindMatchBinding? = null
    private val binding get() = _binding!!
    private lateinit var session: SessionManager
    private lateinit var locationViewModel: LocationViewModel
    private val sports = listOf("Basketball", "Tennis", "Badminton", "Volleyball", "Football", "Pickleball", "Billiards", "Bowling")
    private val modesBySport = mapOf(
        "Basketball" to listOf("1v1", "2v2", "3v3", "5v5"),
        "Tennis"     to listOf("Singles", "Doubles"),
        "Badminton"  to listOf("Singles", "Doubles"),
        "Volleyball" to listOf("2v2", "4v4", "6v6"),
        "Football" to listOf("5v5", "7v7", "11v11"),
        "Pickleball" to listOf("Singles", "Doubles"),
        "Billiards"  to listOf( "8-Ball", "9-Ball", "10-Ball", "Snooker"),
        "Bowling" to listOf("Singles", "Doubles", "Team")
    )

    private val formats = listOf("Friendly", "Competitive", "Practice")
    private val hours   = listOf(
        "1:00", "2:00", "3:00", "4:00", "5:00", "6:00",
        "7:00", "8:00", "9:00", "10:00", "11:00", "12:00"
    )
    private val periods = listOf("AM", "PM")

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentFindMatchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        locationViewModel = ViewModelProvider(requireActivity())[LocationViewModel::class.java]
        session = SessionManager(requireContext())

        setupSpinners()

        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnFindMatch.setOnClickListener {
            findLobbies()
        }
    }

    // all spinners, be clickable
    private fun setupSpinners() {

        // sport
        binding.spinnerSport.adapter = ArrayAdapter(
            requireContext(),
            R.layout.item_spinner_selected,
            sports
        )
        binding.spinnerSport.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                val selectedSport = sports[position]
                val modes = modesBySport[selectedSport] ?: listOf("1v1")
                binding.spinnerGameMode.adapter = ArrayAdapter(
                    requireContext(),
                    R.layout.item_spinner_selected,
                    modes
                )
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        // game mode
        binding.spinnerGameMode.adapter = ArrayAdapter(
            requireContext(),
            R.layout.item_spinner_selected,
            modesBySport["Basketball"] ?: listOf("1v1")
        )

        // game format
        binding.spinnerGameFormat.adapter = ArrayAdapter(
            requireContext(),
            R.layout.item_spinner_selected,
            formats
        )

        // game time
        binding.spinnerHour.adapter = ArrayAdapter(
            requireContext(),
            R.layout.item_spinner_selected,
            hours
        )

        // am or pm
        binding.spinnerPeriod.adapter = ArrayAdapter(
            requireContext(),
            R.layout.item_spinner_selected,
            periods
        )
        binding.spinnerHour.setSelection(5)
        binding.spinnerPeriod.setSelection(0)
    }

    // sends a request to the backend then go to findmatchresultfrag once response was received
    private fun findLobbies() {
        val sport      = binding.spinnerSport.selectedItem.toString()
        val gameMode   = binding.spinnerGameMode.selectedItem.toString()
        val gameFormat = binding.spinnerGameFormat.selectedItem.toString()
        val hour       = binding.spinnerHour.selectedItem.toString()
        val period     = binding.spinnerPeriod.selectedItem.toString()
        val time       = "$hour $period"

        val hasPermission = ActivityCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 1001)
            return
        }

        binding.btnFindMatch.isEnabled = false

        // if location is custom
        if (locationViewModel.hasCustomLocation()) {
            val lat = locationViewModel.customLat!!
            val lng = locationViewModel.customLng!!

            Log.d("FITFIND", "Using custom pinned location: lat=$lat, lng=$lng")

            lifecycleScope.launch {
                try {
                    val resp = RetrofitClient.api.findMatch(
                        com.fitfind.app.models.FindMatchRequest(
                            sport_type = sport,
                            game_mode = gameMode,
                            game_format = gameFormat,
                            scheduled_time = time,
                            user_lat = lat,
                            user_lng = lng,
                            user_id = session.getUserId(),
                            skill_level = session.getSkill()
                        )
                    )

                    Log.d("FITFIND", "Find match response: ${resp.code()}")
                    Log.d("FITFIND", "Find match body: ${resp.body()}")

                    if (resp.isSuccessful && resp.body() != null) {
                        val body = resp.body()!!
                        if (body.success) {
                            val bundle = Bundle().apply {
                                putParcelableArrayList(
                                    "matched_lobbies",
                                    ArrayList(body.top_lobbies)
                                )
                            }
                            findNavController().navigate(
                                R.id.action_findMatchFragment_to_findMatchResultFragment,
                                bundle
                            )
                        } else {
                            Toast.makeText(requireContext(), "No lobbies matched your preferences! Try a different sport, mode, or time.", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(requireContext(), "Could not find any lobbies right now.  Try a different sport, mode, time, or location.", Toast.LENGTH_SHORT).show()
                    }

                } catch (e: Exception) {
                    Log.d("FITFIND", "Error: ${e.message}")
                    Toast.makeText(requireContext(), "Network error: ${e.message}", Toast.LENGTH_LONG).show()
                } finally {
                    binding.btnFindMatch.isEnabled = true
                }
            }

            // if location is default
        } else {
            val locationClient = LocationServices.getFusedLocationProviderClient(requireActivity())
            locationClient.lastLocation.addOnSuccessListener { location ->

                val lat = location?.latitude  ?: 14.4081
                val lng = location?.longitude ?: 121.0415

                Log.d("FITFIND", "Find match request: sport=$sport, mode=$gameMode, format=$gameFormat, time=$time, lat=$lat, lng=$lng")

                lifecycleScope.launch {
                    try {
                        val resp = RetrofitClient.api.findMatch(
                            com.fitfind.app.models.FindMatchRequest(
                                sport_type = sport,
                                game_mode = gameMode,
                                game_format = gameFormat,
                                scheduled_time = time,
                                user_lat = lat,
                                user_lng = lng,
                                user_id = session.getUserId(),
                                skill_level = session.getSkill()
                            )
                        )

                        Log.d("FITFIND", "Find match response: ${resp.code()}")
                        Log.d("FITFIND", "Find match body: ${resp.body()}")

                        if (resp.isSuccessful && resp.body() != null) {
                            val body = resp.body()!!
                            if (body.success) {
                                val bundle = Bundle().apply {
                                    putParcelableArrayList(
                                        "matched_lobbies",
                                        ArrayList(body.top_lobbies)
                                    )
                                }
                                findNavController().navigate(
                                    R.id.action_findMatchFragment_to_findMatchResultFragment,
                                    bundle
                                )
                                // error msg for when there is not matched lobby
                            } else {
                                Toast.makeText(requireContext(), "No lobbies matched your preferences! Try a different sport, mode, or time.", Toast.LENGTH_SHORT).show()
                            }
                            // error msg if there is no lobbies available
                        } else {
                            Toast.makeText(requireContext(), "Could not find any lobbies right now.  Try a different sport, mode, time, or location.", Toast.LENGTH_SHORT).show()
                        }

                    } catch (e: Exception) {
                        Log.d("FITFIND", "Error: ${e.message}")
                        Toast.makeText(requireContext(), "Network error: ${e.message}", Toast.LENGTH_LONG).show()
                    } finally {
                        binding.btnFindMatch.isEnabled = true
                    }
                }
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        if (requestCode == 1001 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(requireContext(), "Location granted! Please press Find Match again.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}