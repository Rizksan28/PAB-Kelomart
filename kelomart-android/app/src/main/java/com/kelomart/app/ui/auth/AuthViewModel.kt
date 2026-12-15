package com.kelomart.app.ui.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kelomart.app.data.ApiException
import com.kelomart.app.data.GoogleAuth
import com.kelomart.app.data.GoogleSignInResult
import com.kelomart.app.data.Repository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val successMessage: String? = null
)

class AuthViewModel(private val repo: Repository) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun reset() { _state.value = AuthUiState() }

    fun login(email: String, password: String) {
        val errors = mutableMapOf<String, String>()
        if (!Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email.trim())) errors["email"] = "Format email tidak valid"
        if (password.isEmpty()) errors["password"] = "Password wajib diisi"
        if (errors.isNotEmpty()) { _state.value = AuthUiState(fieldErrors = errors); return }
        submit { repo.login(email, password) }
    }

    fun register(name: String, email: String, password: String, confirm: String) {
        val errors = mutableMapOf<String, String>()
        if (name.trim().length < 2) errors["name"] = "Nama minimal 2 karakter"
        if (!Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email.trim())) errors["email"] = "Format email tidak valid"
        if (password.length < 6) errors["password"] = "Password minimal 6 karakter"
        if (confirm != password) errors["confirm"] = "Konfirmasi password tidak sama"
        if (errors.isNotEmpty()) { _state.value = AuthUiState(fieldErrors = errors); return }
        submit { repo.register(name, email, password) }
    }

    fun signInWithGoogle(activityContext: Context) {
        _state.value = AuthUiState(loading = true)
        viewModelScope.launch {
            when (val res = GoogleAuth.signIn(activityContext)) {
                is GoogleSignInResult.Success -> {
                    repo.googleLogin(res.idToken)
                        .onSuccess { _state.value = AuthUiState() }
                        .onFailure { e ->
                            val api = e as? ApiException
                            _state.value = AuthUiState(error = e.message, fieldErrors = api?.fieldErrors ?: emptyMap())
                        }
                }
                GoogleSignInResult.Cancelled -> _state.value = AuthUiState()
                GoogleSignInResult.NotConfigured -> _state.value = AuthUiState(
                    error = "Login Google belum dikonfigurasi (GOOGLE_WEB_CLIENT_ID kosong)."
                )
                is GoogleSignInResult.Error -> _state.value = AuthUiState(error = res.message)
            }
        }
    }

    fun saveProfile(
        name: String,
        phone: String,
        address: String,
        avatarBytes: ByteArray? = null,
        onDone: () -> Unit = {}
    ) {
        val errors = mutableMapOf<String, String>()
        if (name.trim().length < 2) errors["name"] = "Nama minimal 2 karakter"
        val normalizedPhone = phone.replace(" ", "").replace("-", "").trim()
        if (!Regex("""^(\+62|62|0)8[0-9]{7,12}$""").matches(normalizedPhone)) {
            errors["phone"] = "Nomor HP tidak valid (contoh: 081234567890)"
        }
        val trimmedAddr = address.trim()
        if (trimmedAddr.isNotEmpty() && (trimmedAddr.length < 10 || trimmedAddr.length > 255)) {
            errors["address"] = "Alamat harus 10–255 karakter (atau kosongkan)"
        }
        if (errors.isNotEmpty()) {
            _state.value = AuthUiState(fieldErrors = errors)
            return
        }

        _state.value = AuthUiState(loading = true)
        viewModelScope.launch {
            if (avatarBytes != null) {
                repo.uploadAvatar(avatarBytes, "image/jpeg").onFailure { e ->
                    _state.value = AuthUiState(error = e.message)
                    return@launch
                }
            }
            repo.updateProfile(name, normalizedPhone, trimmedAddr.ifEmpty { null })
                .onSuccess {
                    _state.value = AuthUiState(successMessage = "Profil disimpan")
                    onDone()
                }
                .onFailure { e ->
                    val api = e as? ApiException
                    _state.value = AuthUiState(error = e.message, fieldErrors = api?.fieldErrors ?: emptyMap())
                }
        }
    }

    fun updatePin(pin: String, currentPin: String? = null, onDone: () -> Unit = {}) {
        if (!Regex("""^\d{6}$""").matches(pin)) {
            _state.value = AuthUiState(error = "PIN harus 6 digit angka")
            return
        }
        _state.value = AuthUiState(loading = true)
        viewModelScope.launch {
            repo.updatePin(pin, currentPin)
                .onSuccess {
                    _state.value = AuthUiState(successMessage = "PIN berhasil disimpan")
                    onDone()
                }
                .onFailure { e ->
                    val api = e as? ApiException
                    _state.value = AuthUiState(error = e.message, fieldErrors = api?.fieldErrors ?: emptyMap())
                }
        }
    }

    fun resetPinWithPassword(newPin: String, password: String, onDone: () -> Unit = {}) {
        val errors = mutableMapOf<String, String>()
        if (!Regex("""^\d{6}$""").matches(newPin)) errors["new_pin"] = "PIN harus 6 digit angka"
        if (password.isEmpty()) errors["password"] = "Password wajib diisi"
        if (errors.isNotEmpty()) { _state.value = AuthUiState(fieldErrors = errors); return }

        _state.value = AuthUiState(loading = true)
        viewModelScope.launch {
            repo.resetPinWithPassword(newPin, password)
                .onSuccess {
                    _state.value = AuthUiState(successMessage = "PIN berhasil direset")
                    onDone()
                }
                .onFailure { e ->
                    val api = e as? ApiException
                    _state.value = AuthUiState(error = e.message, fieldErrors = api?.fieldErrors ?: emptyMap())
                }
        }
    }

    fun resetPinWithGoogle(newPin: String, activityContext: Context, onDone: () -> Unit = {}) {
        if (!Regex("""^\d{6}$""").matches(newPin)) {
            _state.value = AuthUiState(error = "PIN harus 6 digit angka")
            return
        }
        _state.value = AuthUiState(loading = true)
        viewModelScope.launch {
            when (val res = GoogleAuth.signIn(activityContext)) {
                is GoogleSignInResult.Success -> {
                    repo.resetPinWithGoogle(newPin, res.idToken)
                        .onSuccess {
                            _state.value = AuthUiState(successMessage = "PIN berhasil direset")
                            onDone()
                        }
                        .onFailure { e -> _state.value = AuthUiState(error = e.message) }
                }
                GoogleSignInResult.Cancelled -> _state.value = AuthUiState()
                GoogleSignInResult.NotConfigured -> _state.value = AuthUiState(error = "Login Google belum dikonfigurasi")
                is GoogleSignInResult.Error -> _state.value = AuthUiState(error = res.message)
            }
        }
    }

    private fun submit(call: suspend () -> Result<*>) {
        _state.value = AuthUiState(loading = true)
        viewModelScope.launch {
            call().onSuccess {
                _state.value = AuthUiState()
            }.onFailure { e ->
                val api = e as? ApiException
                _state.value = AuthUiState(error = e.message, fieldErrors = api?.fieldErrors ?: emptyMap())
            }
        }
    }

    fun logout(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.logout()
            onDone()
        }
    }
}
