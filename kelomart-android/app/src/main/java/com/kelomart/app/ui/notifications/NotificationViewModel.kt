package com.kelomart.app.ui.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kelomart.app.data.AppNotification
import com.kelomart.app.data.Repository
import com.kelomart.app.ui.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NotificationViewModel(private val repo: Repository) : ViewModel() {
    private val _state = MutableStateFlow<UiState<List<AppNotification>>>(UiState.Loading)
    val state: StateFlow<UiState<List<AppNotification>>> = _state.asStateFlow()

    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init { load() }

    fun load(refresh: Boolean = false) {
        if (refresh) _isRefreshing.value = true
        else if (_state.value !is UiState.Success) _state.value = UiState.Loading

        viewModelScope.launch {
            repo.notifications(50)
                .onSuccess { resp ->
                    _state.value = UiState.Success(resp.items)
                    _unreadCount.value = resp.unreadCount
                }
                .onFailure {
                    if (!refresh) _state.value = UiState.Error(it.message ?: "Gagal memuat notifikasi")
                }
            _isRefreshing.value = false
        }
    }

    fun markRead(id: Int) {
        val current = (_state.value as? UiState.Success)?.data ?: return
        val target = current.firstOrNull { it.id == id } ?: return
        if (target.isRead) return

        // Optimistic update (aman direkonsiliasi)
        _state.value = UiState.Success(current.map { if (it.id == id) it.copy(isRead = true) else it })
        _unreadCount.value = (_unreadCount.value - 1).coerceAtLeast(0)

        viewModelScope.launch {
            repo.markNotificationRead(id).onFailure { load(refresh = true) }
        }
    }

    fun markAllRead() {
        val current = (_state.value as? UiState.Success)?.data ?: return
        if (_unreadCount.value == 0) return

        _state.value = UiState.Success(current.map { it.copy(isRead = true) })
        _unreadCount.value = 0

        viewModelScope.launch {
            repo.markAllNotificationsRead().onFailure { load(refresh = true) }
        }
    }
}
