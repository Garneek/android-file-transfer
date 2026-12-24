package com.plat.osmium.domain

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.plat.osmium.OsmiumApplication
import com.plat.osmium.db.entity.Directory
import com.plat.osmium.db.DatabaseRepository
import com.plat.osmium.db.entity.Server
import com.plat.osmium.utils.addToQueue
import com.plat.osmium.utils.defaultDir
import com.plat.osmium.utils.formatPath
import com.plat.osmium.utils.getFilesInDirectory
import com.plat.osmium.utils.toDatabaseEntries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainScreenViewModel : ViewModel() {
    private val repository: DatabaseRepository = OsmiumApplication.appInstance.databaseRepository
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

    private val _isLoading: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    fun uploadFiles(directory: Directory) = viewModelScope.launch {
        withContext(Dispatchers.IO) {
            _isLoading.value = true
            val s = repository.serverById(directory.serverId ?: -1)
            if (s != null)
                getFilesInDirectory(directory.path).toDatabaseEntries(s).addToQueue(repository)
            _isLoading.value = false
        }
    }
}

