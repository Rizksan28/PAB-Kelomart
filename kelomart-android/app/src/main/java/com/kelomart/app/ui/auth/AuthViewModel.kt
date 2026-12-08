package com.kelomart.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kelomart.app.data.ApiException
import com.kelomart.app.data.Repository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val fieldErrors: Map<String, String> = emptyMap()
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

    private fun submit(call: suspend () -> Result<*>) {
        _state.value = AuthUiState(loading = true)
        viewModelScope.launch {
            call().onSuccess {
                _state.value = AuthUiState() // SessionStore berubah, navigasi mengikuti otomatis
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
