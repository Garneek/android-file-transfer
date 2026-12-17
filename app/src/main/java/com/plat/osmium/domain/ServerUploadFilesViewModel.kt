package com.plat.osmium.domain

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.plat.osmium.OsmiumApplication
import com.plat.osmium.db.DatabaseRepository
import com.plat.osmium.db.entity.File
import com.plat.osmium.db.entity.Server
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ServerUploadFilesViewModel(serverId: Int) : ViewModel() {
  private val repository: DatabaseRepository = OsmiumApplication.appInstance.databaseRepository

  val server: Flow<Server?> = repository.flowServerById(serverId)
  val files: Flow<List<File>> = repository.flowFilesFromServer(serverId)

  private val _currentFiles: MutableStateFlow<List<File>> = MutableStateFlow(listOf())
  val currentFiles: StateFlow<List<File>> = _currentFiles.asStateFlow()

  private val _pickerOpen: MutableStateFlow<Boolean> = MutableStateFlow(false)
  val pickerOpen: StateFlow<Boolean> = _pickerOpen.asStateFlow()

  fun openFilePicker(){}
  fun closeFilePicker(){}

  fun addFiles(files: List<java.io.File>){}
  fun deleteFile(file: File){}

  fun confirm(navBack: () -> Unit){}

  class Factory(private val serverId: Int) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      if (modelClass.isAssignableFrom(ServerUploadFilesViewModel::class.java)) {
        @Suppress("UNCHECKED_CAST") return ServerUploadFilesViewModel(serverId) as T
      }
      throw IllegalArgumentException("Unknown ViewModel class")
    }
  }
}