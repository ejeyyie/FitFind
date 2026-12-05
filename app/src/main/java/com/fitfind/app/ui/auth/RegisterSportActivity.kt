package com.fitfind.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.fitfind.app.api.RetrofitClient
import com.fitfind.app.databinding.ActivityRegisterSportBinding
import com.fitfind.app.models.RegisterRequest
import com.fitfind.app.ui.MainActivity
import com.fitfind.app.utils.SessionManager
import kotlinx.coroutines.launch

class RegisterSportActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterSportBinding
    private var selectedSport: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterSportBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Back button
        binding.btnBack.setOnClickListener { finish() }

        // Sport selection map
        val sportMap = mapOf(
            binding.sportBadminton  to "Badminton",
            binding.sportBasketball to "Basketball",
            binding.sportBilliards  to "Billiards",
            binding.sportBowling    to "Bowling",
            binding.sportFootball   to "Football",
            binding.sportPickleball to "Pickleball",
            binding.sportTennis     to "Tennis",
            binding.sportVolleyball to "Volleyball"
        )

        sportMap.forEach { (view, sportName) ->
            view.setOnClickListener {
                sportMap.keys.forEach { it.isSelected = false }
                view.isSelected = true
                selectedSport = sportName
                updateSportTextColors(sportMap, view)
            }
        }

        // Sign Up button
        binding.btnSignUp.setOnClickListener {

            // Validate sport
            if (selectedSport.isEmpty()) {
                Toast.makeText(this, "Please select a sport", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Validate skill
            val chipId = binding.chipGroupSkill.checkedChipId
            if (chipId == android.view.View.NO_ID) {
                Toast.makeText(this, "Please select a skill level", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val skill = binding.chipGroupSkill
                .findViewById<com.google.android.material.chip.Chip>(chipId)
                ?.text.toString()

            // Get data passed from RegisterActivity
            val name     = intent.getStringExtra("name") ?: ""
            val username = intent.getStringExtra("username") ?: ""
            val password = intent.getStringExtra("password") ?: ""
            val age      = intent.getIntExtra("age", 0)
            val gender   = intent.getStringExtra("gender") ?: ""

            // Call register API
            lifecycleScope.launch {
                try {
                    val session  = SessionManager(this@RegisterSportActivity)
                    val response = RetrofitClient.api.register(
                        RegisterRequest(
                            username   = username,
                            password   = password,
                            name       = name,
                            age        = age,
                            gender     = gender,
                            skill_level = skill,
                            sport_type = selectedSport
                        )
                    )
                    if (response.isSuccessful) {
                        val body    = response.body()!!
                        val profile = body.profile
                        session.saveSession(
                            userId     = body.user_id,
                            name       = profile.name,
                            username   = username,
                            sportType  = profile.sport_type,
                            skillLevel = profile.skill_level,
                            age        = profile.age,
                            gender     = profile.gender,
                            isAdmin    = false
                        )
                        Toast.makeText(
                            this@RegisterSportActivity,
                            body.message,
                            Toast.LENGTH_SHORT
                        ).show()
                        startActivity(Intent(this@RegisterSportActivity, MainActivity::class.java))
                        finishAffinity()
                    } else {
                        val msg = response.errorBody()?.string() ?: "Registration failed"
                        Toast.makeText(this@RegisterSportActivity, msg, Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(
                        this@RegisterSportActivity,
                        "Network error: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun updateSportTextColors(
        sportMap: Map<LinearLayout, String>,
        selectedView: LinearLayout
    ) {
        sportMap.keys.forEach { view ->
            val label = view.getChildAt(1) as? TextView
            if (view == selectedView) {
                label?.setTextColor(0xFFFFFFFF.toInt())
            } else {
                label?.setTextColor(0xFF1A3A5C.toInt())
            }
        }
    }
}