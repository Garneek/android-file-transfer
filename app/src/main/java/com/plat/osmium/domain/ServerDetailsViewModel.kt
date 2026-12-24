package com.plat.osmium.domain

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plat.osmium.MainActivity
import com.plat.osmium.OsmiumApplication
import com.plat.osmium.R
import com.plat.osmium.db.DatabaseRepository
import com.plat.osmium.db.entity.DownloadStatus
import com.plat.osmium.db.entity.File
import com.plat.osmium.db.entity.Server
import com.plat.osmium.db.entity.TransferDirection
import com.plat.osmium.db.entity.TransferQueue
import com.plat.osmium.utils.FileType
import com.plat.osmium.utils.NavInjections
import com.plat.osmium.utils.ServerScreen
import com.plat.osmium.utils.deleteOnDevice
import com.plat.osmium.utils.type
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

class ServerDetailsViewModel(serverId: Int) : ViewModel() {
    init {
        NavInjections.injections[ServerScreen] = {
            playbackJob?.cancel()
            MainActivity.activityInstance.dropMediaPlayer()
            NavInjections.injections.remove(ServerScreen)
        }
    }

    enum class Filter {
        Image, Video, Audio, Other
    }

    enum class Order(val resourceId: Int) {
        Name(R.string.order_name), NameAsc(R.string.order_name_asc), Size(R.string.order_size), SizeAsc(
            R.string.order_size_ascending
        )
    }

    private val _filters: MutableStateFlow<Set<Filter>> =
        MutableStateFlow(setOf(Filter.Image, Filter.Video, Filter.Audio, Filter.Other))
    val filters: StateFlow<Set<Filter>> = _filters.asStateFlow()

    private val _previewing: MutableStateFlow<File?> = MutableStateFlow(null)
    val previewing: StateFlow<File?> = _previewing.asStateFlow()

    private val _order: MutableStateFlow<Order> = MutableStateFlow(Order.Name)
    val order: StateFlow<Order> = _order.asStateFlow()

    private val repository: DatabaseRepository = OsmiumApplication.appInstance.databaseRepository
    val server: Flow<Server?> = repository.flowServerById(serverId)
    val files: Flow<List<File>> =
        order.combine(
            filters.combine(repository.flowFilesFromServerUploaded(serverId)) { filters, v ->
                val im = filters.contains(Filter.Image)
                val vi = filters.contains(Filter.Video)
                val au = filters.contains(Filter.Audio)
                val ot = filters.contains(Filter.Other)
                v.filter { x ->
                    when (x.type()) {
                        FileType.Audio -> au
                        FileType.Video -> vi
                        FileType.Image -> im
                        FileType.Other -> ot
                    }
                }
            }) { order, v ->
            when (order) {
                Order.Name, Order.SizeAsc -> v.sortedBy { x ->
                    when (order) {
                        Order.Name -> x.relativePath.lowercase()
                        Order.SizeAsc -> x.size.toString().padStart(16, '0')
                    }
                }

                else -> v.sortedByDescending { x ->
                    when (order) {
                        Order.NameAsc -> x.relativePath.lowercase()
                        Order.Size -> x.size.toString().padStart(16, '0')
                    }
                }
            }
        }


    private val _listView: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val listView: StateFlow<Boolean> = _listView.asStateFlow()

    fun prepareThumbnails(server: Server, files: List<File>) = viewModelScope.launch {
        withContext(Dispatchers.IO) {
            OsmiumApplication.appInstance.networkManager.prepareThumbnails(
                server,
                files,
                viewModelScope
            )
        }
    }

    fun toggleFilter(contains: Boolean, filter: Filter) =
        if (contains)
            _filters.value -= filter
        else
            _filters.value += filter

    fun toggleView() {
        _listView.value = !listView.value
    }

    fun nextOrdering() {
        val ordering = order.value
        _order.value = when (ordering) {
            Order.Name -> Order.NameAsc
            Order.NameAsc -> Order.Size
            Order.Size -> Order.SizeAsc
            Order.SizeAsc -> Order.Name
        }
    }

    fun preview(file: File?) {
        _previewing.value = file
    }

    private val _filePlaying: MutableStateFlow<File?> = MutableStateFlow(null)
    val filePlaying: StateFlow<File?> = _filePlaying.asStateFlow()

    private val _playbackPosition: MutableStateFlow<Float> = MutableStateFlow(0f)
    val playbackPosition: StateFlow<Float> = _playbackPosition.asStateFlow()

    private val _paused: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val paused: StateFlow<Boolean> = _paused.asStateFlow()

    fun playFile(file: File?) {
        _filePlaying.value = file
    }

    fun setPause(p: Boolean) {
        _paused.value = p
    }

    var playbackJob: Job? = null
    fun trackPlaybackPosition() {
        playbackJob = viewModelScope.launch {
            withContext(Dispatchers.IO) {
                while (true) {
                    val mp = MainActivity.activityInstance.mediaPlayer
                    if (mp == null || _filePlaying.value == null) {
                        _playbackPosition.value = 0f
                        _filePlaying.value = null
                        break
                    }
                    if (!mp.isPlaying) {
                        if (filePlaying.value?.type() != FileType.Video) {
                            _filePlaying.value = null
                            _playbackPosition.value = 0f
                        } else
                            _paused.value = true
                        break
                    }

                    _playbackPosition.value = mp.currentPosition.toFloat() / mp.duration.toFloat()
                    delay(50.milliseconds)
                }
            }
        }
        playbackJob?.start()
    }


    fun downloadFile(file: File) = viewModelScope.launch {
        withContext(Dispatchers.IO) {
            repository.updateFile(file.copy(downloadStatus = DownloadStatus.Downloading))

            repository.addToTransferQueue(
                TransferQueue(
                    0,
                    file.id,
                    direction = TransferDirection.Download
                )
            )
        }
    }

    fun removeFile(file: File) = viewModelScope.launch {
        withContext(Dispatchers.IO) {
            file.deleteOnDevice(repository)
        }
    }

    class Factory(private val serverId: Int) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ServerDetailsViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST") return ServerDetailsViewModel(serverId) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}