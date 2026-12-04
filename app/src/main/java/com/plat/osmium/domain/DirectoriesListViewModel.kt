package com.plat.osmium.domain

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.plat.osmium.db.Directory
import com.plat.osmium.db.OsmiumRepository
import com.plat.osmium.db.Server
import com.plat.osmium.utils.formatPath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class DirectoriesListViewModel(private val repository: OsmiumRepository) : ViewModel() {
  val directories: Flow<List<Directory>> = repository.allDirs
  val servers: Flow<List<Server>> = repository.allServers

  val directoryTfState: TextFieldState = TextFieldState()
  val serverTfState: TextFieldState = TextFieldState()

  enum class ManagementDialogState {
    Start,
    Edit,
    EditDirectory,
    EditServer,
    ConfirmDelete,
    Closed,
  }

  private val _managementDialog: MutableStateFlow<ManagementDialogState> =
    MutableStateFlow(ManagementDialogState.Closed)
  val managementDialog: StateFlow<ManagementDialogState> = _managementDialog.asStateFlow()

  private val _dialogEntry: MutableStateFlow<Directory?> = MutableStateFlow(null)
  val dialogEntry: StateFlow<Directory?> = _dialogEntry.asStateFlow()

  fun setDialogEntry(dir: Directory) = viewModelScope.launch {
    _dialogEntry.value = dir
    directoryTfState.setTextAndPlaceCursorAtEnd(dir.path.formatPath())
    val sid: Int? = dir.serverId
    var text: String? = null
    if (sid != null) { // NULLS HERE ?????
      val server = repository.serverById(sid)
      text = server?.name
    }
    serverTfState.setTextAndPlaceCursorAtEnd(text ?: "None")
  }

  fun setDialogState(state: ManagementDialogState) {
    _managementDialog.value = state
  }

  fun addDirectory(dir: Directory) = viewModelScope.launch {
    repository.insertDir(dir)
  }

  fun deleteCurrentDirectory() = viewModelScope.launch {
    if (dialogEntry.value != null)
      repository.deleteDir(dialogEntry.value!!)
  }

  fun updateDirectory(directory: File? = null, serverId: Int? = null) = viewModelScope.launch {
    val dr = dialogEntry.value
    if (dr != null) {
      val dir = Directory(
        id = dr.id,
        path = directory?.path ?: dr.path,
        serverId = serverId ?: dr.serverId,
      )
      repository.updateDir(dir)
      setDialogEntry(dir)
    }
  }

  fun uploadFiles(idx: Int) {}

  class Factory(private val repository: OsmiumRepository) :
    ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      if (modelClass.isAssignableFrom(DirectoriesListViewModel::class.java)) {
        @Suppress("UNCHECKED_CAST")
        return DirectoriesListViewModel(repository) as T
      }
      throw IllegalArgumentException("Unknown ViewModel class")
    }
  }

}

