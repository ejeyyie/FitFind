package com.fitfind.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.fitfind.app.databinding.ActivityRegisterBinding

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding

    private val genders = listOf("Male", "Female", "Other")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.spinnerGender.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            genders
        )

        binding.btnSaveContinue.setOnClickListener {
            android.util.Log.d("RegisterActivity", "Save & Continue clicked!")

            val name     = binding.etName.text.toString().trim()
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            val ageStr   = binding.etAge.text.toString().trim()

            android.util.Log.d("RegisterActivity", "name=$name user=$username pass=$password age=$ageStr")

            if (name.isEmpty() || username.isEmpty() || password.isEmpty() || ageStr.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val age = ageStr.toIntOrNull()
            if (age == null || age < 10 || age > 100) {
                Toast.makeText(this, "Please enter a valid age", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val gender = genders[binding.spinnerGender.selectedItemPosition]

            val intent = Intent(this, SportSkillActivity::class.java).apply {
                putExtra("name", name)
                putExtra("username", username)
                putExtra("password", password)
                putExtra("age", age)
                putExtra("gender", gender)
            }
            startActivity(intent)
        }

        binding.tvLogin.setOnClickListener { finish() }
    }
}