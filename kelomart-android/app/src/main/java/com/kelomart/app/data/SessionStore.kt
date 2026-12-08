package com.kelomart.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Menyimpan token dan data pengguna yang sedang login. */
class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("kelomart_session", Context.MODE_PRIVATE)

    private val _user = MutableStateFlow(readUser())
    val user: StateFlow<User?> = _user.asStateFlow()

    val token: String? get() = prefs.getString("token", null)

    fun save(token: String, user: User) {
        prefs.edit()
            .putString("token", token)
            .putInt("id", user.id)
            .putString("name", user.name)
            .putString("email", user.email)
            .putString("role", user.role)
            .apply()
        _user.value = user
    }

    fun clear() {
        prefs.edit().clear().apply()
        _user.value = null
    }

    private fun readUser(): User? {
        if (prefs.getString("token", null) == null) return null
        return User(
            id = prefs.getInt("id", 0),
            name = prefs.getString("name", "") ?: "",
            email = prefs.getString("email", "") ?: "",
            role = prefs.getString("role", "customer") ?: "customer"
        )
    }
}
