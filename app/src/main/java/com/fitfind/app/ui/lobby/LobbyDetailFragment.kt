package com.fitfind.app.ui.lobby

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.fitfind.app.R
import com.fitfind.app.api.RetrofitClient
import com.fitfind.app.databinding.FragmentLobbyDetailBinding
import com.fitfind.app.models.JoinLobbyRequest
import com.fitfind.app.models.LeaveLobbyRequest
import com.fitfind.app.utils.SessionManager
import kotlinx.coroutines.launch

class LobbyDetailFragment : Fragment() {

    private var _binding: FragmentLobbyDetailBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLobbyDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        val lobbyId = arguments?.getString("lobby_id")

        if (lobbyId.isNullOrEmpty()) {
            Toast.makeText(requireContext(), "Lobby not found", Toast.LENGTH_SHORT).show()
            findNavController().navigateUp()
            return
        }

        fetchLobbyDetails(lobbyId)
    }

    private fun fetchLobbyDetails(lobbyId: String) {
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getLobby(lobbyId)
                Log.d("FITFIND", "Lobby detail response: ${response.code()}")

                if (response.isSuccessful && response.body() != null) {
                    val lobby = response.body()!!.lobby
                    bindLobbyDetails(lobby)
                } else {
                    Toast.makeText(requireContext(), "Failed to load lobby details", Toast.LENGTH_SHORT).show()
                }

            } catch (e: Exception) {
                Log.d("FITFIND", "Error: ${e.message}")
                Toast.makeText(requireContext(), "Network error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun bindLobbyDetails(lobby: com.fitfind.app.models.Lobby) {
        val session = SessionManager(requireContext())
        val userId  = session.getUserId()

        binding.tvLobbyBannerName.text    = lobby.lobbyName
        binding.tvLobbySport.text         = lobby.sportType
        binding.tvLobbyTime.text          = lobby.time
        binding.tvLobbyMode.text          = lobby.gameMode
        binding.tvLobbyFormat.text        = lobby.gameType

        if (lobby.status == "full" || lobby.playersRequired <= 0) {
            binding.tvLobbyPlayersNeeded.text = "Lobby is full"
        } else {
            binding.tvLobbyPlayersNeeded.text = "Looking for ${lobby.playersRequired} Player(s)"
        }

        binding.tvLobbyFacility.text      = lobby.facilityName.ifEmpty { lobby.location }
        binding.tvHostName.text           = lobby.name
        binding.tvHostSkill.text          = lobby.skillLevel

        // joined players
        val usersJoined = lobby.usersJoined
        if (usersJoined.isNullOrEmpty()) {
            binding.tvNoPlayersJoined.visibility    = View.VISIBLE
            binding.playersJoinedContainer.visibility = View.GONE
        } else {
            binding.tvNoPlayersJoined.visibility    = View.GONE
            binding.playersJoinedContainer.visibility = View.VISIBLE
            binding.playersJoinedContainer.removeAllViews()

            usersJoined.forEach { joinedUserId ->
                lifecycleScope.launch {
                    try {
                        val profileResponse = RetrofitClient.api.getProfile(joinedUserId)

                        if (profileResponse.isSuccessful && profileResponse.body() != null) {
                            val profile = profileResponse.body()!!.profile
                            val name    = profile["name"]?.toString() ?: "Unknown"

                            val playerView = LayoutInflater.from(requireContext())
                                .inflate(R.layout.item_player_avatar, binding.playersJoinedContainer, false)

                            playerView.findViewById<TextView>(R.id.tvPlayerName).text = name
                            binding.playersJoinedContainer.addView(playerView)
                        }

                    } catch (e: Exception) {
                        Log.d("FITFIND", "Error fetching player profile: ${e.message}")
                    }
                }
            }
        }

        // button visibility
        val isHost    = lobby.createdBy == userId
        val hasJoined = usersJoined?.contains(userId) == true
        val isFull    = lobby.status == "full"
        val isClosed  = lobby.status == "closed"

        when {
            isHost -> {
                if (isClosed) {
                    // if lobby was closed by the host, show "this lobby was closed" or something
                    binding.btnJoinLobby.visibility       = View.GONE
                    binding.btnLeaveLobby.visibility      = View.GONE
                    binding.btnCloseLobby.visibility      = View.GONE
                    binding.tvLobbyFullBadge.visibility   = View.GONE
                    binding.tvLobbyClosedBadge.visibility = View.VISIBLE
                } else {
                    // default view -> just show close lobby buttn
                    binding.btnJoinLobby.visibility       = View.GONE
                    binding.btnLeaveLobby.visibility      = View.GONE
                    binding.tvLobbyFullBadge.visibility   = View.GONE
                    binding.tvLobbyClosedBadge.visibility = View.GONE
                    binding.btnCloseLobby.visibility      = View.VISIBLE
                }
            }
            hasJoined -> {
                // already joined -> show leave button
                binding.btnJoinLobby.visibility     = View.GONE
                binding.btnLeaveLobby.visibility    = View.VISIBLE
                binding.tvLobbyFullBadge.visibility = View.GONE
                binding.tvLobbyClosedBadge.visibility = View.GONE
            }
            isFull -> {
                // full and this user isn't part of it -> show this
                binding.btnJoinLobby.visibility     = View.GONE
                binding.btnLeaveLobby.visibility    = View.GONE
                binding.tvLobbyFullBadge.visibility = View.VISIBLE
                binding.tvLobbyClosedBadge.visibility = View.GONE
            }
            isClosed -> {
                // lobby is closed -> show this
                binding.btnJoinLobby.visibility     = View.GONE
                binding.btnLeaveLobby.visibility    = View.GONE
                binding.tvLobbyClosedBadge.visibility = View.VISIBLE
            }
            else -> {
                // not joined yet, still has slots -> show join button
                binding.btnJoinLobby.visibility     = View.VISIBLE
                binding.btnLeaveLobby.visibility    = View.GONE
                binding.tvLobbyFullBadge.visibility = View.GONE
                binding.tvLobbyClosedBadge.visibility = View.GONE
            }
        }

        // join button
        binding.btnJoinLobby.setOnClickListener {
            binding.btnJoinLobby.isEnabled = false
            lifecycleScope.launch {
                try {
                    val response = RetrofitClient.api.joinLobby(
                        JoinLobbyRequest(user_id = userId, lobby_id = lobby.id)
                    )
                    if (response.isSuccessful && response.body() != null) {
                        Toast.makeText(requireContext(), response.body()!!.message, Toast.LENGTH_SHORT).show()
                        findNavController().navigateUp()
                    } else {
                        val error = response.errorBody()?.string() ?: "Failed to join lobby"
                        Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show()
                        binding.btnJoinLobby.isEnabled = true
                    }
                } catch (e: Exception) {
                    Toast.makeText(requireContext(), "Network error: ${e.message}", Toast.LENGTH_LONG).show()
                    binding.btnJoinLobby.isEnabled = true
                }
            }
        }

        // leave button
        binding.btnLeaveLobby.setOnClickListener {
            // show confirmation dialog before actually leaving
            androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Leave Lobby")
                .setMessage("Are you sure you want to leave this lobby?")
                .setPositiveButton("Leave") { _, _ ->
                    binding.btnLeaveLobby.isEnabled = false
                    lifecycleScope.launch {
                        try {
                            val response = RetrofitClient.api.leaveLobby(
                                LeaveLobbyRequest(user_id = userId, lobby_id = lobby.id)
                            )
                            if (response.isSuccessful && response.body() != null) {
                                Toast.makeText(requireContext(), response.body()!!.message, Toast.LENGTH_SHORT).show()
                                findNavController().navigateUp()
                            } else {
                                val error = response.errorBody()?.string() ?: "Failed to leave lobby"
                                Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show()
                                binding.btnLeaveLobby.isEnabled = true
                            }
                        } catch (e: Exception) {
                            Toast.makeText(requireContext(), "Network error: ${e.message}", Toast.LENGTH_LONG).show()
                            binding.btnLeaveLobby.isEnabled = true
                        }
                    }
                }
                .setNegativeButton("Cancel", null) // null means just dismiss the dialog
                .show()
        }

        // close lobby button
        binding.btnCloseLobby.setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Close Lobby")
                .setMessage("Are you sure you want to close this lobby? This cannot be undone.")
                .setPositiveButton("Close Lobby") { _, _ ->
                    binding.btnCloseLobby.isEnabled = false
                    lifecycleScope.launch {
                        try {
                            val response = RetrofitClient.api.closeLobby(
                                com.fitfind.app.models.CloseLobbyRequest(
                                    user_id  = userId,
                                    lobby_id = lobby.id
                                )
                            )
                            if (response.isSuccessful && response.body() != null) {
                                Toast.makeText(requireContext(), response.body()!!.message, Toast.LENGTH_SHORT).show()
                                findNavController().navigateUp()
                            } else {
                                val error = response.errorBody()?.string() ?: "Failed to close lobby"
                                Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show()
                                binding.btnCloseLobby.isEnabled = true
                            }
                        } catch (e: Exception) {
                            Toast.makeText(requireContext(), "Network error: ${e.message}", Toast.LENGTH_LONG).show()
                            binding.btnCloseLobby.isEnabled = true
                        }
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}