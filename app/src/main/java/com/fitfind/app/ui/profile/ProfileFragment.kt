package com.fitfind.app.ui.profile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.fitfind.app.databinding.FragmentProfileBinding
import com.fitfind.app.ui.auth.LoginActivity
import com.fitfind.app.utils.SessionManager

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private lateinit var session: SessionManager

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        session = SessionManager(requireContext())

        loadProfile()

        binding.btnLogout.setOnClickListener {
            session.clearSession()
            startActivity(Intent(requireContext(), LoginActivity::class.java))
            requireActivity().finishAffinity()
        }
    }

    private fun loadProfile() {
        binding.tvName.text       = "${session.getName()}"
        binding.tvUsername.text   = "@${session.getUsername()}"
        binding.tvSport.text      = "${session.getSportType()}"
        binding.tvSkill.text      = "${session.getSkill()}"
        binding.tvAge.text        = "${session.getAge()}"
        binding.tvGender.text     = "${session.getGender()}"
        binding.tvAdminBadge.visibility = if (session.isAdmin()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
