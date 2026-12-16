package com.plat.osmium.domain

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plat.osmium.db.SettingsRepository
import com.plat.osmium.db.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class UserSettingsViewModel(private val repository: SettingsRepository) : ViewModel() {
    companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    val settings: StateFlow<UserSettings> = repository.settings
        .stateIn(viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            UserSettings())

    fun setDefaultServer(v: Int?) = viewModelScope.launch { repository.setDefaultServer(v) }
    fun setDeviceName(v: String) = viewModelScope.launch { repository.setDeviceName(v) }
    fun setImagePreview(v: Boolean) = viewModelScope.launch { repository.setImagePreview(v) }
    fun setMediaPreview(v: Boolean) = viewModelScope.launch { repository.setMediaPreview(v) }
    // one powinny być zmienialne?
    fun setDefaultServerPassword(v: String) = viewModelScope.launch { repository.setDefaultServerPassword(v) }
    fun setDefaultDownloadDirectory(v: String) = viewModelScope.launch { repository.setDefaultDownloadDirectory(v) }

    class Factory(private val repository: SettingsRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(UserSettingsViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return UserSettingsViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}