package com.plat.osmium.domain

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plat.osmium.OsmiumApplication
import com.plat.osmium.db.DatabaseRepository
import com.plat.osmium.db.SettingsRepository
import com.plat.osmium.db.UserSettings
import com.plat.osmium.db.entity.Server
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class UserSettingsViewModel() : ViewModel() {
  private val settingsRepository: SettingsRepository =
    OsmiumApplication.appInstance.settingsRepository
  private val dbRepository: DatabaseRepository = OsmiumApplication.appInstance.databaseRepository
  val servers: Flow<List<Server>> = dbRepository.allServers

  private val _pickingDirectory: MutableStateFlow<Boolean> = MutableStateFlow(false)
  val pickingDirectory: StateFlow<Boolean> = _pickingDirectory.asStateFlow()

  private val _pickingServer: MutableStateFlow<Boolean> = MutableStateFlow(false)
  val pickingServer: StateFlow<Boolean> = _pickingServer.asStateFlow()


  companion object {
    const val STOP_TIMEOUT_MILLIS = 5000L
  }

  val settings: StateFlow<UserSettings> = settingsRepository.settings
    .stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      UserSettings()
    )

  fun startPickingDirectory() {
    _pickingDirectory.value = true
  }
  fun stopPickingDirectory() {
    _pickingDirectory.value = false
  }
  fun startPickingServer() {
    _pickingServer.value = true
  }
  fun stopPickingServer() {
    _pickingServer.value = false
  }
  fun setDefaultServer(v: Int?) = viewModelScope.launch { settingsRepository.setDefaultServer(v) }
  fun setDeviceName(v: String) = viewModelScope.launch { settingsRepository.setDeviceName(v) }
  fun setImagePreview(v: Boolean) = viewModelScope.launch { settingsRepository.setImagePreview(v) }
  fun setMediaPreview(v: Boolean) = viewModelScope.launch { settingsRepository.setMediaPreview(v) }
  fun setDefaultServerPassword(v: String) =
    viewModelScope.launch { settingsRepository.setDefaultServerPassword(v) }

  fun setDefaultDownloadDirectory(v: String) =
    viewModelScope.launch { settingsRepository.setDefaultDownloadDirectory(v) }

  class Factory : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      if (modelClass.isAssignableFrom(UserSettingsViewModel::class.java)) {
        @Suppress("UNCHECKED_CAST")
        return UserSettingsViewModel() as T
      }
      throw IllegalArgumentException("Unknown ViewModel class")
    }
  }
}