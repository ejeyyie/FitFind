package com.fitfind.app.ui.lobby

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.fitfind.app.R
import com.fitfind.app.api.RetrofitClient
import com.fitfind.app.databinding.FragmentCreateLobbyBinding
import com.fitfind.app.models.CreateLobbyRequest
import com.fitfind.app.models.Facility
import com.fitfind.app.utils.SessionManager
import kotlinx.coroutines.launch

// TODO - make the initial spinner text "select a ___"

class CreateLobbyFragment : Fragment() {
    private var _binding: FragmentCreateLobbyBinding? = null
    private val binding get() = _binding!!
    private lateinit var session: SessionManager
    private var facilityList: List<Facility> = emptyList()
    private var filteredFacilityList: List<Facility> = emptyList()

    // spinner values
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
    private val periods     = listOf("AM", "PM")
    private var preselectedFacilityId: String? = null
    private var preselectedFacilityName: String? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCreateLobbyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        session = SessionManager(requireContext())

        setupSpinners()
        fetchFacilities()

        preselectedFacilityId   = arguments?.getString("facility_id")
        preselectedFacilityName = arguments?.getString("facility_name")

        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnCreateLobby.setOnClickListener {
            createLobby()
        }
    }

    // setting up the spinner clickables
    private fun setupSpinners() {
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
                updateFacilitySpinner(selectedSport)
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
        binding.spinnerGameMode.adapter = ArrayAdapter(
            requireContext(),
            R.layout.item_spinner_selected,
            modesBySport["Basketball"] ?: listOf("1v1")
        )
        binding.spinnerGameFormat.adapter = ArrayAdapter(
            requireContext(),
            R.layout.item_spinner_selected,
            formats
        )
        binding.spinnerHour.adapter = ArrayAdapter(
            requireContext(),
            R.layout.item_spinner_selected,
            hours
        )
        binding.spinnerPeriod.adapter = ArrayAdapter(
            requireContext(),
            R.layout.item_spinner_selected,
            periods
        )
        binding.spinnerHour.setSelection(5)
        binding.spinnerPeriod.setSelection(0)

        binding.spinnerFacility.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            listOf("Loading facilities...")
        )
    }

    // updates the facility spinner section when the user selected a specific sport
    // user chosen basketball -> only shows facilities with basketball in it
    private fun updateFacilitySpinner(selectedSport: String) {
        if (facilityList.isEmpty()) return

        val filtered = facilityList.filter { facility ->
            facility.sport_type.any { sport ->
                sport.trim().lowercase() == selectedSport.lowercase()
            }
        }

        val facilityNames: List<String>
        if (filtered.isEmpty()) {
            facilityNames = listOf("No facilities for this sport")
            filteredFacilityList = emptyList()
        } else {
            facilityNames = filtered.map { it.name ?: "" }
            filteredFacilityList = filtered
        }

        val facilityAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            facilityNames
        )
        facilityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerFacility.adapter = facilityAdapter
    }
    // the function that actually filters the facility spinner based on selected sport
    private fun fetchFacilities() {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getFacilities()

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    facilityList = body.facilities.filter { it.is_active }

                    val currentSport = binding.spinnerSport.selectedItem.toString()
                    updateFacilitySpinner(currentSport)

                    if (!preselectedFacilityId.isNullOrEmpty()) {
                        val index = filteredFacilityList.indexOfFirst { it.id == preselectedFacilityId }
                        if (index != -1) {
                            binding.spinnerFacility.setSelection(index)
                        }
                    }


                } else {
                    Toast.makeText(requireContext(), "Failed to load facilities", Toast.LENGTH_SHORT).show()
                }

            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Network error loading facilities: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    private fun createLobby() {
        val lobbyName = binding.etLobbyName.text.toString().trim()

        if (facilityList.isEmpty()) {
            Toast.makeText(requireContext(), "Facilities not loaded yet, please wait", Toast.LENGTH_SHORT).show()
            return
        }

        // user inputs binding
        val sport           = binding.spinnerSport.selectedItem.toString()
        val gameMode        = binding.spinnerGameMode.selectedItem.toString()
        val gameFormat      = binding.spinnerGameFormat.selectedItem.toString()
        val hour            = binding.spinnerHour.selectedItem.toString()
        val period          = binding.spinnerPeriod.selectedItem.toString()
        val time            = "$hour $period"

        val playersRequired = binding.etPlayersNeeded.text.toString().toIntOrNull() ?: 1
        if (playersRequired < 1) {
            Toast.makeText(requireContext(), "Please enter a valid number of players needed", Toast.LENGTH_SHORT).show()
            return
        }

        // max players check based on selected game mode
        val maxPlayers = when (gameMode.lowercase()) {
            "1v1"     -> 2
            "2v2"     -> 4
            "3v3"     -> 6
            "4v4"     -> 8
            "5v5"     -> 10
            "6v6"     -> 12
            "7v7"     -> 14
            "11v11"   -> 22
            "singles" -> 2
            "doubles" -> 4
            "8-ball"  -> 2
            "9-ball"  -> 2
            "10-ball" -> 2
            "snooker" -> 2
            "team"    -> 5
            else      -> 99
        }

        if (playersRequired > maxPlayers) {
            Toast.makeText(
                requireContext(),
                "$gameMode lobbies can only look for up to $maxPlayers players",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        // filtered facility based on chosen sport binding
        val selectedIndex    = binding.spinnerFacility.selectedItemPosition
        val selectedFacility = filteredFacilityList[selectedIndex]
        val facilityId       = selectedFacility.id ?: ""
        val facilityName     = selectedFacility.name ?: ""

        Log.d("FITFIND", "Creating lobby: sport=$sport, mode=$gameMode, time=$time, facility=$facilityName ($facilityId)")

        // user login validation hmm
        val userId = session.getUserId()
        if (userId.isEmpty()) {
            Toast.makeText(requireContext(), "You must be logged in to create a lobby", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnCreateLobby.isEnabled = false

        // I AM REQUESTING API!!
        lifecycleScope.launch {
            try {
                val resp = RetrofitClient.api.createLobby(
                    CreateLobbyRequest(
                        user_id          = userId,
                        facility_id      = facilityId,
                        sport_type       = sport,
                        game_mode        = gameMode,
                        game_format      = gameFormat,
                        time             = time,
                        location         = facilityName,
                        players_required = playersRequired,
                        lobby_name       = lobbyName
                    )
                )

                if (resp.isSuccessful && resp.body() != null) { // I GOT THE RESPONSE API!!
                    val body = resp.body()!!
                    Toast.makeText(requireContext(), body.message, Toast.LENGTH_SHORT).show()
                    findNavController().navigateUp()
                } else {
                    Toast.makeText(requireContext(), "Error: ${resp.errorBody()?.string()}", Toast.LENGTH_LONG).show()
                }

            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Network error: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                binding.btnCreateLobby.isEnabled = true
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}