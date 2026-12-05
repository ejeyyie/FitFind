package com.fitfind.app.utils

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("fitfind_session", Context.MODE_PRIVATE)

    companion object {
        const val KEY_USER_ID    = "user_id"
        const val KEY_NAME       = "name"
        const val KEY_USERNAME   = "username"
        const val KEY_SPORT_TYPE = "sport_type"
        const val KEY_SKILL      = "skill_level"
        const val KEY_AGE        = "age"
        const val KEY_GENDER     = "gender"
        const val KEY_IS_ADMIN   = "is_admin"
        const val KEY_LOGGED_IN  = "is_logged_in"
    }

    fun saveSession(
        userId: String,
        name: String,
        username: String,
        sportType: String,
        skillLevel: String,
        age: Int,
        gender: String,
        isAdmin: Boolean
    ) {
        prefs.edit().apply {
            putString(KEY_USER_ID, userId)
            putString(KEY_NAME, name)
            putString(KEY_USERNAME, username)
            putString(KEY_SPORT_TYPE, sportType)
            putString(KEY_SKILL, skillLevel)
            putInt(KEY_AGE, age)
            putString(KEY_GENDER, gender)
            putBoolean(KEY_IS_ADMIN, isAdmin)
            putBoolean(KEY_LOGGED_IN, true)
            apply()
        }
    }

    fun getUserId()    = prefs.getString(KEY_USER_ID, "") ?: ""
    fun getName()      = prefs.getString(KEY_NAME, "") ?: ""
    fun getUsername()  = prefs.getString(KEY_USERNAME, "") ?: ""
    fun getSportType() = prefs.getString(KEY_SPORT_TYPE, "") ?: ""
    fun getSkill()     = prefs.getString(KEY_SKILL, "") ?: ""
    fun getAge()       = prefs.getInt(KEY_AGE, 0)
    fun getGender()    = prefs.getString(KEY_GENDER, "") ?: ""
    fun isAdmin()      = prefs.getBoolean(KEY_IS_ADMIN, false)
    fun isLoggedIn()   = prefs.getBoolean(KEY_LOGGED_IN, false)

    fun clearSession() {
        prefs.edit().clear().apply()
    }
}
