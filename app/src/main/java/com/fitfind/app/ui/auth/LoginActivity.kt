package com.fitfind.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.fitfind.app.api.RetrofitClient
import com.fitfind.app.databinding.ActivityLoginBinding
import com.fitfind.app.models.LoginRequest
import com.fitfind.app.ui.MainActivity
import com.fitfind.app.utils.SessionManager
import kotlinx.coroutines.launch
import com.fitfind.app.ui.admin.AdminActivity

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var session: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        session = SessionManager(this)
        binding.btnLogin.setOnClickListener { doLogin() }

        binding.tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun doLogin() {
        val username = binding.etUsername.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
            return
        }

        setLoading(true)

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.login(LoginRequest(username, password))
                if (response.isSuccessful) {
                    val body = response.body()!!
                    val profile = body.profile
                    session.saveSession(
                        userId    = body.user_id,
                        name      = profile.name,
                        username  = username,
                        sportType = profile.sport_type,
                        skillLevel = profile.skill_level,
                        age       = profile.age,
                        gender    = profile.gender,
                        isAdmin   = body.is_admin
                    )
                    Toast.makeText(this@LoginActivity, body.message, Toast.LENGTH_SHORT).show()
                    if (body.is_admin) {
                        startActivity(Intent(this@LoginActivity, AdminActivity::class.java))
                    } else {
                        startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                    }
                    finish()
                } else {
                    val msg = response.errorBody()?.string() ?: "Login failed"
                    Toast.makeText(this@LoginActivity, extractDetail(msg), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@LoginActivity, "Network error: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                setLoading(false)
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.btnLogin.isEnabled = !loading
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
    }

    private fun extractDetail(raw: String): String {
        return try {
            val idx = raw.indexOf("\"detail\":\"")
            if (idx >= 0) raw.substring(idx + 10, raw.indexOf("\"", idx + 10)) else raw
        } catch (e: Exception) { raw }
    }
}
