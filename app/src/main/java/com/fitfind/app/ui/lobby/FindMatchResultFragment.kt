package com.fitfind.app.ui.lobby

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.fitfind.app.R
import com.fitfind.app.databinding.FragmentFindMatchResultBinding
import com.fitfind.app.models.MatchedLobby

class FindMatchResultFragment : Fragment() {
    private var _binding: FragmentFindMatchResultBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFindMatchResultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        // ── unpack matched lobbies from bundle ────────────────────────────────
        val lobbies = arguments?.getParcelableArrayList<MatchedLobby>("matched_lobbies")

        if (lobbies.isNullOrEmpty()) {
            showEmptyState()
        } else {
            displayResults(lobbies)
        }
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
    private fun displayResults(lobbies: List<MatchedLobby>) {
        val container = binding.matchResultsContainer
        container.removeAllViews()

        lobbies.forEachIndexed { index, lobby ->
            val itemView = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_lobby_card, container, false)

            itemView.findViewById<TextView>(R.id.tvSportIcon).text =
                getSportIcon(lobby.sport_type)

            itemView.findViewById<TextView>(R.id.tvLobbyHostName).text = lobby.lobby_name
            itemView.findViewById<TextView>(R.id.tvLobbyFacility).text = "${lobby.facility_name}: ${lobby.sport_type}"
            itemView.findViewById<TextView>(R.id.tvLobbyDetails).text = "${lobby.game_mode} | ${lobby.game_format} | ${lobby.scheduled_time}"
            itemView.findViewById<TextView>(R.id.tvLobbyPlayers).text  = "Looking for - ${lobby.players_required} Player(s) · ${"%.1f".format(lobby.distance_km)} km away"
            Log.d("FITFIND", "Lobby ${index + 1}: name=${lobby.lobby_name}, scheduled_time=${lobby.scheduled_time}")

            // navigate to lobby detail on tap
            itemView.setOnClickListener {
                val bundle = Bundle().apply {
                    putString("lobby_id", lobby.lobby_id)
                }
                findNavController().navigate(R.id.action_findMatchResultFragment_to_lobbyDetailFragment, bundle)
            }

            container.addView(itemView)

            // divider between items
            if (index < lobbies.size - 1) {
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

    private fun showEmptyState() {
        val container = binding.matchResultsContainer
        container.removeAllViews()

        val tv = TextView(requireContext()).apply {
            text     = "No matching lobbies found! Try adjusting your inputs, or create you own lobby."
            textSize = 14f
            setTextColor(0xFF8A9BAD.toInt())
            setPadding(32, 48, 32, 48)
            gravity  = android.view.Gravity.CENTER
        }
        container.addView(tv)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}