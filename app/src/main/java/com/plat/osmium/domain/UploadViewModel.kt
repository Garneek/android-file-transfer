package com.plat.osmium.domain

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plat.osmium.OsmiumApplication
import com.plat.osmium.db.DatabaseRepository
import com.plat.osmium.db.entity.DownloadStatus
import com.plat.osmium.db.entity.File
import com.plat.osmium.db.entity.FileChunk
import com.plat.osmium.db.entity.Server
import com.plat.osmium.db.entity.TransferDirection
import com.plat.osmium.db.entity.TransferQueue
import com.plat.osmium.db.entity.UploadState
import com.plat.osmium.utils.getChunks
import com.plat.osmium.utils.randomString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class UploadViewModel(serverId: Int) : ViewModel() {
    private val repository: DatabaseRepository = OsmiumApplication.appInstance.databaseRepository

    val server: Flow<Server?> = repository.flowServerById(serverId)
    val files: Flow<List<File>> = repository.flowFilesFromServer(serverId)

    private val _currentFiles: MutableStateFlow<List<File>> = MutableStateFlow(listOf())
    val currentFiles: StateFlow<List<File>> = _currentFiles.asStateFlow()

    private val _pickerOpen: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val pickerOpen: StateFlow<Boolean> = _pickerOpen.asStateFlow()

    private val _fabExpanded: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val fabExpanded: StateFlow<Boolean> = _fabExpanded.asStateFlow()

    private val _isLoading: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()


    fun setFabExpanded(v: Boolean) {
        _fabExpanded.value = v
    }

    fun openFilePicker() {
        _pickerOpen.value = true
    }

    fun closeFilePicker() {
        _pickerOpen.value = false
    }

    fun addFiles(files: List<java.io.File>, server: Server) = viewModelScope.launch {
        withContext(Dispatchers.IO) {
            _currentFiles.value += files.map { f ->
                File(
                    randomString(),
                    server.id,
                    relativePath = f.name,
                    size = getFileSize(f),
                    chunkN = 0,
                    chunkSize = 524288,
                    thumbnailUri = f.path,
                    downloadStatus = DownloadStatus.Downloaded,
                    uploadState = UploadState.None,
                    transferIndex = 0,
                    onDevicePath = f.path
                )
            }
        }
    }

    fun deleteFile(file: File) {
        _currentFiles.value -= file
    }

    fun confirm(navBack: () -> Unit) = viewModelScope.launch {
        _isLoading.value = true
        withContext(Dispatchers.IO) {
            var files = currentFiles.value
            val fileChunks = files.map { v -> v.getChunks() }
            files = files.mapIndexed { idx, f -> f.copy(chunkN = fileChunks[idx].size) }
            val allChunks =
                fileChunks.fold<List<FileChunk>, List<FileChunk>>(listOf()) { l, v -> l + v }

            repository.insertFiles(files)
            repository.insertChunks(allChunks)
            repository.addToTransferQueue(files.map { f ->
                TransferQueue(
                    0,
                    f.id,
                    TransferDirection.Upload
                )
            })
        }
        _isLoading.value = false
        navBack()
    }

    class Factory(private val serverId: Int) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(UploadViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST") return UploadViewModel(serverId) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}