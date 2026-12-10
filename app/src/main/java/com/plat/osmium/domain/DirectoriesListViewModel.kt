package com.plat.osmium.domain

import android.app.Dialog
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.plat.osmium.OsmiumApplication
import com.plat.osmium.R
import com.plat.osmium.db.Directory
import com.plat.osmium.db.OsmiumRepository
import com.plat.osmium.db.Server
import com.plat.osmium.utils.defaultDir
import com.plat.osmium.utils.formatPath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class DirectoriesListViewModel : ViewModel() {
  private val repository: OsmiumRepository = OsmiumApplication.appInstance.databaseRepository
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

  enum class DialogType {
    Edit, Add
  }

  private val _managementDialog: MutableStateFlow<ManagementDialogState> =
    MutableStateFlow(ManagementDialogState.Closed)
  val managementDialog: StateFlow<ManagementDialogState> = _managementDialog.asStateFlow()

  private val _dialogType: MutableStateFlow<DialogType> = MutableStateFlow(DialogType.Edit)
  val dialogType: StateFlow<DialogType> = _dialogType.asStateFlow()


  private val _dialogEntry: MutableStateFlow<Directory?> = MutableStateFlow(null)
  val dialogEntry: StateFlow<Directory?> = _dialogEntry.asStateFlow()

  fun setDialogEntry(dir: Directory, noneText: String = "None") = viewModelScope.launch {
    _dialogEntry.value = dir
    directoryTfState.setTextAndPlaceCursorAtEnd(dir.path.formatPath())
    val sid: Int? = dir.serverId
    var text: String? = null
    if (sid != null) {
      val server = repository.serverById(sid)
      text = server?.name
    }
    serverTfState.setTextAndPlaceCursorAtEnd(text ?: noneText)
  }

  fun setDialogState(state: ManagementDialogState) {
    _managementDialog.value = state
  }

  fun startAdding(noneText: String) {
    setDialogEntry(Directory(path = defaultDir().path + "/Download"), noneText)
    _managementDialog.value = ManagementDialogState.Edit
    _dialogType.value = DialogType.Add
  }

  fun startEditing(directory: Directory, noneText: String) {
    setDialogEntry(directory, noneText)
    _managementDialog.value = ManagementDialogState.Start
    _dialogType.value = DialogType.Edit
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
      if (dialogType.value == DialogType.Edit)
        repository.updateDir(dir)
      setDialogEntry(dir)
    }
  }

  fun saveDirectory() = viewModelScope.launch {
    val dr = dialogEntry.value
    if (dr != null) {
      repository.insertDir(dr)
      setDialogEntry(dr)
    }
  }

  fun uploadFiles(idx: Int) {}
}

