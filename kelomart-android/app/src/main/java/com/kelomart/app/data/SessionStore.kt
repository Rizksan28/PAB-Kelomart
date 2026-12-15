package com.kelomart.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Menyimpan token & profil pengguna secara terenkripsi, plus preferensi non-sensitif. */
class SessionStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences = createSecurePrefs(appContext)
    private val uiPrefs: SharedPreferences = appContext.getSharedPreferences("kelomart_ui_prefs", Context.MODE_PRIVATE)

    init {
        migrateLegacyPrefsIfNeeded()
    }

    private val _user = MutableStateFlow(readUser())
    val user: StateFlow<User?> = _user.asStateFlow()

    val token: String? get() = prefs.getString("token", null)

    var onboardingSeen: Boolean
        get() = uiPrefs.getBoolean("onboarding_seen", false)
        set(value) {
            uiPrefs.edit().putBoolean("onboarding_seen", value).apply()
        }

    fun getRecentSearches(): List<String> {
        val raw = uiPrefs.getString("recent_searches", "") ?: ""
        return raw.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.take(10)
    }

    fun addRecentSearch(term: String) {
        val clean = term.trim()
        if (clean.length < 2) return
        val updated = (listOf(clean) + getRecentSearches().filterNot { it.equals(clean, ignoreCase = true) }).take(10)
        uiPrefs.edit().putString("recent_searches", updated.joinToString("\n")).apply()
    }

    fun clearRecentSearches() {
        uiPrefs.edit().remove("recent_searches").apply()
    }

    fun save(token: String, user: User) {
        prefs.edit()
            .putString("token", token)
            .apply { putUserFields(this, user) }
            .apply()
        _user.value = user
    }

    fun updateUser(user: User) {
        if (token == null) return
        prefs.edit()
            .apply { putUserFields(this, user) }
            .apply()
        _user.value = user
    }

    fun clear() {
        prefs.edit().clear().apply()
        _user.value = null
    }

    private fun putUserFields(editor: SharedPreferences.Editor, user: User) {
        editor.putInt("id", user.id)
            .putString("name", user.name)
            .putString("email", user.email)
            .putString("role", user.role)
            .putString("phone", user.phone)
            .putString("address", user.address)
            .putString("avatar_url", user.avatarUrl)
            .putBoolean("has_pin", user.hasPin)
            .putBoolean("has_password", user.hasPassword)
            .putBoolean("profile_complete", user.profileComplete)
    }

    private fun readUser(): User? {
        if (prefs.getString("token", null) == null) return null
        return User(
            id = prefs.getInt("id", 0),
            name = prefs.getString("name", "") ?: "",
            email = prefs.getString("email", "") ?: "",
            role = prefs.getString("role", "customer") ?: "customer",
            phone = prefs.getString("phone", null),
            address = prefs.getString("address", null),
            avatarUrl = prefs.getString("avatar_url", null),
            hasPin = prefs.getBoolean("has_pin", false),
            hasPassword = prefs.getBoolean("has_password", true),
            profileComplete = prefs.getBoolean("profile_complete", false)
        )
    }

    private fun migrateLegacyPrefsIfNeeded() {
        val legacy = appContext.getSharedPreferences("kelomart_session", Context.MODE_PRIVATE)
        val oldToken = legacy.getString("token", null)
        if (oldToken != null && prefs.getString("token", null) == null) {
            prefs.edit()
                .putString("token", oldToken)
                .putInt("id", legacy.getInt("id", 0))
                .putString("name", legacy.getString("name", ""))
                .putString("email", legacy.getString("email", ""))
                .putString("role", legacy.getString("role", "customer"))
                .apply()
        }
        if (legacy.all.isNotEmpty()) {
            legacy.edit().clear().apply()
        }
    }

    private fun createSecurePrefs(context: Context): SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "kelomart_secure_session",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (_: Exception) {
        // Fallback jika keystore perangkat bermasalah
        context.getSharedPreferences("kelomart_secure_fallback", Context.MODE_PRIVATE)
    }
}
