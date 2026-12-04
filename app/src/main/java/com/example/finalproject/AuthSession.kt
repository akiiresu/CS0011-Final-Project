package com.example.finalproject

import android.content.Context
import android.content.Intent

object AuthSession {
    private const val PREFS = "auth_session"
    private const val KEY_LOGGED_IN = "logged_in"
    private const val KEY_ROLE = "role"

    fun signIn(context: Context, role: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_LOGGED_IN, true).putString(KEY_ROLE, role).apply()
    }
    fun isLoggedIn(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_LOGGED_IN, false)
    fun getRole(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ROLE, "") ?: ""
    fun logOut(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        context.startActivity(Intent(context, LoginActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        })
    }
}
