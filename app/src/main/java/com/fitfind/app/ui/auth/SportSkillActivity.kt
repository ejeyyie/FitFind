package com.fitfind.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.fitfind.app.api.RetrofitClient
import com.fitfind.app.databinding.ActivitySportSkillBinding
import com.fitfind.app.models.RegisterRequest
import com.fitfind.app.ui.MainActivity
import com.fitfind.app.utils.SessionManager
import kotlinx.coroutines.launch

class SportSkillActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySportSkillBinding
    private var selectedSport: String = ""

    // list of general sport question for new users to answer
    // each question has 3 choices: beginner = 1pt, intermediate = 2pts, pro = 3pts
    private val questions = listOf(
        Triple(
            "How long have you been playing sports regularly?",
            listOf("Less than 1 year", "1 to 3 years", "More than 3 years"),
            listOf(1, 2, 3)
        ),
        Triple(
            "How often do you play or train in a week?",
            listOf("Rarely or never", "1 to 2 times a week", "3 or more times a week"),
            listOf(1, 2, 3)
        ),
        Triple(
            "Have you ever joined an organized league or competition?",
            listOf("Never", "Once or twice", "Yes, regularly"),
            listOf(1, 2, 3)
        ),
        Triple(
            "How well do you know the rules of your chosen sport?",
            listOf("I know the basics", "I know most of the rules", "I know the rules very well"),
            listOf(1, 2, 3)
        ),
        Triple(
            "How do you perform under pressure during a game?",
            listOf("I struggle and make mistakes", "I manage but sometimes lose focus", "I stay calm and perform well"),
            listOf(1, 2, 3)
        ),
        Triple(
            "How would you describe your physical fitness level?",
            listOf("I get tired quickly", "I have average stamina", "I have good stamina and endurance"),
            listOf(1, 2, 3)
        ),
        Triple(
            "Can you execute the basic techniques of your sport consistently?",
            listOf("Still learning the basics", "I can do them most of the time", "Yes, consistently and accurately"),
            listOf(1, 2, 3)
        ),
        Triple(
            "How do you handle losing or making mistakes in a game?",
            listOf("I get frustrated easily", "I accept it but it takes time", "I learn from it and move on quickly"),
            listOf(1, 2, 3)
        ),
        Triple(
            "Have you ever coached or mentored others in your sport?",
            listOf("No, never", "Informally helped a friend", "Yes, I have coached or trained others"),
            listOf(1, 2, 3)
        ),
        Triple(
            "How would you rate your overall sports skill level?",
            listOf("Beginner — still learning", "Intermediate — comfortable playing", "Pro — highly skilled and experienced"),
            listOf(1, 2, 3)
        )
    )

    // tracks selected answer score per question
    private val selectedScores = mutableListOf<Int>().apply {
        repeat(10) { add(0) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySportSkillBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        setupSportSelection()
        setupQuiz()

        binding.btnSignUp.setOnClickListener {
            submitRegistration()
        }
    }

    private fun setupSportSelection() {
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
    }

    private fun setupQuiz() {
        val container = binding.quizContainer
        container.removeAllViews()

        questions.forEachIndexed { index, (question, choices, scores) ->

            // question number + text
            val questionText = TextView(this)
            questionText.text = (index + 1).toString() + ". " + question
            questionText.textSize = 14f
            questionText.setTextColor(android.graphics.Color.parseColor("#1A3A5C"))
            questionText.setTypeface(null, android.graphics.Typeface.BOLD)
            questionText.setPadding(0, if (index == 0) 0 else 24, 0, 12)
            container.addView(questionText)

            // radio group for clickable choices
            val radioGroup = RadioGroup(this)
            radioGroup.orientation = RadioGroup.VERTICAL
            radioGroup.tag = index

            choices.forEachIndexed { choiceIndex, choiceText ->
                val radioButton = RadioButton(this)
                radioButton.text = choiceText
                radioButton.textSize = 13f
                radioButton.setTextColor(android.graphics.Color.parseColor("#5A7A90"))
                radioButton.tag = scores[choiceIndex]
                radioGroup.addView(radioButton)
            }

            radioGroup.setOnCheckedChangeListener { group, checkedId ->
                val selectedButton = group.findViewById<RadioButton>(checkedId)
                val score = selectedButton?.tag as? Int ?: 0
                selectedScores[index] = score
            }
            container.addView(radioGroup)
        }
    }

    // assigns skill level based on total quiz score
    private fun calculateSkillLevel(): String {
        val total = selectedScores.sum()
        return when {
            total <= 16 -> "Beginner"
            total <= 23 -> "Intermediate"
            else        -> "Advanced"
        }
    }

    // register ze user
    private fun submitRegistration() {

        if (selectedSport.isEmpty()) {
            Toast.makeText(this, "Please select a sport", Toast.LENGTH_SHORT).show()
            return
        }

        // validate all questions answered
        val unanswered = selectedScores.count { it == 0 }
        if (unanswered > 0) {
            Toast.makeText(this, "Please answer all $unanswered remaining question(s)", Toast.LENGTH_SHORT).show()
            return
        }

        val skillLevel = calculateSkillLevel()

        // get data passed from RegisterActivity
        val name     = intent.getStringExtra("name") ?: ""
        val username = intent.getStringExtra("username") ?: ""
        val password = intent.getStringExtra("password") ?: ""
        val age      = intent.getIntExtra("age", 0)
        val gender   = intent.getStringExtra("gender") ?: ""

        binding.btnSignUp.isEnabled = false
        binding.progressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                val session  = SessionManager(this@SportSkillActivity)
                val response = RetrofitClient.api.register(
                    RegisterRequest(
                        username    = username,
                        password    = password,
                        name        = name,
                        age         = age,
                        gender      = gender,
                        skill_level = skillLevel,
                        sport_type  = selectedSport
                    )
                )

                if (response.isSuccessful) {
                    val body    = response.body()!!
                    val profile = body.profile

                    Toast.makeText(
                        this@SportSkillActivity,
                        "Welcome to FitFind, $username!",
                        Toast.LENGTH_LONG
                    ).show()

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

                    startActivity(Intent(this@SportSkillActivity, MainActivity::class.java))
                    finishAffinity()

                } else {
                    val msg = response.errorBody()?.string() ?: "Registration failed"
                    Toast.makeText(this@SportSkillActivity, msg, Toast.LENGTH_LONG).show()
                }

            } catch (e: Exception) {
                Toast.makeText(
                    this@SportSkillActivity,
                    "Network error: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                binding.btnSignUp.isEnabled = true
                binding.progressBar.visibility = View.GONE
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