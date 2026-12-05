package com.fitfind.app.ui.lobby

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
import com.fitfind.app.databinding.FragmentLobbyBinding
import com.fitfind.app.models.Lobby
import com.fitfind.app.utils.SessionManager
import com.fitfind.app.utils.TextUtils
import kotlinx.coroutines.launch

class LobbyFragment : Fragment() {

    private var _binding: FragmentLobbyBinding? = null
    private val binding get() = _binding!!
    private lateinit var session: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLobbyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        session = SessionManager(requireContext())

        binding.btnCreateLobby.setOnClickListener {
            findNavController().navigate(R.id.createLobbyFragment)
        }

        binding.btnFindMatch.setOnClickListener {
            findNavController().navigate(R.id.findMatchFragment)
        }
    }

    override fun onResume() {
        super.onResume()
        loadLobbies()
    }

    private fun getSportIcon(sport: String?): String {
        return when (sport?.trim()?.lowercase()) {
            "basketball" -> "🏀"
            "volleyball" -> "🏐"
            "badminton" -> "🏸"
            "football"-> "⚽"
            "tennis" -> "🎾"
            "pickleball" -> "🏓"
            "billiards" -> "🎱"
            "bowling" -> "🎳"
            else -> "🏆"
        }
    }

    // gets, prepares, and loads all lobbies (created, joined, and other's active lobbies)
    private fun loadLobbies() {
        binding.progressBar.visibility = View.VISIBLE
        binding.lobbiesContainer.removeAllViews()
        binding.joinedLobbiesContainer.removeAllViews()
        hideMyLobby()

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getAllLobbies()
                Log.d("FITFIND", "Lobbies response: ${response.code()}")

                if (response.isSuccessful && response.body() != null) {
                    val body       = response.body()!!
                    val userId     = session.getUserId()
                    val allLobbies = body.lobbies

                    // splitting the lobbies into created, joined, and other lobbies
                    val myLobby      = allLobbies.find { it.createdBy == userId }
                    val joinedLobbies = allLobbies.filter { lobby ->
                        lobby.usersJoined?.contains(userId) == true
                    }
                    val otherLobbies = allLobbies.filter { lobby ->
                        lobby.createdBy != userId &&
                                lobby.usersJoined?.contains(userId) != true
                    }

                    // user lobby
                    if (myLobby != null) {
                        showMyLobby(myLobby)
                    } else {
                        hideMyLobby()
                    }

                    // joined lobby
                    if (joinedLobbies.isEmpty()) {
                        binding.cardJoinedLobbiesEmpty.visibility = View.VISIBLE
                        binding.joinedLobbiesContainer.visibility = View.GONE
                    } else {
                        binding.cardJoinedLobbiesEmpty.visibility = View.GONE
                        binding.joinedLobbiesContainer.visibility = View.VISIBLE
                        joinedLobbies.forEach { lobby ->
                            addJoinedLobbyCard(lobby)
                        }
                    }

                    // other lobbies
                    if (otherLobbies.isEmpty()) {
                        showEmptyState()
                    } else {
                        otherLobbies.forEach { lobby ->
                            addLobbyCard(lobby)
                        }
                    }

                } else {
                    showEmptyState()
                    Log.d("FITFIND", "Failed to load lobbies: ${response.code()}")
                }

            } catch (e: Exception) {
                showEmptyState()
                Log.d("FITFIND", "Error loading lobbies: ${e.message}")
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    // for creatd lobbies
    private fun showMyLobby(lobby: Lobby) {
        binding.cardMyLobby.visibility      = View.VISIBLE
        binding.cardMyLobbyEmpty.visibility = View.GONE

        binding.tvMySportIcon.text = getSportIcon(lobby.sportType)

        binding.tvMyLobbyName.text     = lobby.lobbyName
        binding.tvMyLobbyFacility.text = "${lobby.location}: ${lobby.sportType}"
        binding.tvMyLobbyDetails.text  = "${lobby.gameMode} | ${lobby.gameType} | ${lobby.time}"
        binding.tvMyLobbyPlayers.text  = TextUtils.getPlayersText(lobby)

        binding.cardMyLobby.setOnClickListener {
            val bundle = Bundle().apply { putString("lobby_id", lobby.id) }
            findNavController().navigate(R.id.action_lobbyFragment_to_lobbyDetailFragment, bundle)
        }
    }

    private fun hideMyLobby() {
        binding.cardMyLobby.visibility      = View.GONE
        binding.cardMyLobbyEmpty.visibility = View.VISIBLE
    }

    // for joined lobbies
    private fun addJoinedLobbyCard(lobby: Lobby) {
        val container = binding.joinedLobbiesContainer
        val itemView  = LayoutInflater.from(requireContext())
            .inflate(R.layout.item_lobby_card, container, false)

        itemView.findViewById<TextView>(R.id.tvSportIcon).text =
            getSportIcon(lobby.sportType)

        itemView.findViewById<TextView>(R.id.tvLobbyHostName).text = lobby.lobbyName
        itemView.findViewById<TextView>(R.id.tvLobbyFacility).text = "${lobby.location}: ${lobby.sportType}"
        itemView.findViewById<TextView>(R.id.tvLobbyDetails).text  = "${lobby.gameMode} | ${lobby.gameType} | ${lobby.time}"
        itemView.findViewById<TextView>(R.id.tvLobbyPlayers).text  = TextUtils.getPlayersText(lobby)

        itemView.setOnClickListener {
            val bundle = Bundle().apply { putString("lobby_id", lobby.id) }
            findNavController().navigate(R.id.action_lobbyFragment_to_lobbyDetailFragment, bundle)
        }

        container.addView(itemView)
    }

    private fun addLobbyCard(lobby: Lobby) {
        binding.cardLobbiesEmpty.visibility = View.GONE

        val container = binding.lobbiesContainer
        val itemView  = LayoutInflater.from(requireContext())
            .inflate(R.layout.item_lobby_card, container, false)

        itemView.findViewById<TextView>(R.id.tvSportIcon).text =
            getSportIcon(lobby.sportType)

        itemView.findViewById<TextView>(R.id.tvLobbyHostName).text = lobby.lobbyName
        itemView.findViewById<TextView>(R.id.tvLobbyFacility).text = "${lobby.location}: ${lobby.sportType}"
        itemView.findViewById<TextView>(R.id.tvLobbyDetails).text  = "${lobby.gameMode} | ${lobby.gameType} | ${lobby.time} | ${lobby.status}"
        itemView.findViewById<TextView>(R.id.tvLobbyPlayers).text  = TextUtils.getPlayersText(lobby)

        itemView.setOnClickListener {
            val bundle = Bundle().apply { putString("lobby_id", lobby.id) }
            findNavController().navigate(R.id.action_lobbyFragment_to_lobbyDetailFragment, bundle)
        }

        container.addView(itemView)
    }

    private fun showEmptyState() {
        binding.lobbiesContainer.removeAllViews()
        binding.cardLobbiesEmpty.visibility = View.VISIBLE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}