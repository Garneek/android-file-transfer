package com.plat.osmium.domain

import android.util.Log
import androidx.lifecycle.ViewModel
import com.plat.osmium.OsmiumApplication
import com.plat.osmium.db.dao.TransferQueueVisualisationEntry
import com.plat.osmium.db.entity.DownloadStatus
import com.plat.osmium.db.entity.TransferDirection
import com.plat.osmium.db.entity.TransferQueue
import com.plat.osmium.db.entity.UploadState
import com.plat.osmium.db.entity.UploadStatus
import com.plat.osmium.net.NetworkManager
import com.plat.osmium.utils.deleteCached
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

class TransferViewModel : ViewModel() {
    private val repository = OsmiumApplication.appInstance.databaseRepository

    val speedStatistics: Flow<NetworkManager.SpeedStatistics> = flow {
        while (true) {
            emit(OsmiumApplication.appInstance.networkManager.getTransferSpeed())
            delay(500.milliseconds)
        }
    }.flowOn(Dispatchers.IO)

    val visualisationList: Flow<List<TransferQueueVisualisationEntry>> =
        repository.getVisualisationList()

    @OptIn(DelicateCoroutinesApi::class)
    fun cancelTransfer(entry: TransferQueueVisualisationEntry) {
        OsmiumApplication.appInstance.networkManager.cancelRequests(entry.id)

        GlobalScope.launch {
            withContext(Dispatchers.IO) {
                var iterations = 5
                val fid = entry.fileId
                val id = entry.id
                val dir = entry.direction

                repository.deleteTransferQueueElement(TransferQueue(id, fid, entry.direction))

                while (iterations > 0) {
                    iterations--

                    OsmiumApplication.appInstance.networkManager.cancelRequests(id)
                    delay(500.milliseconds)

                    val file = repository.fileById(fid)
                    if (file != null) {
                        val chunks = repository.fileChunks(fid)
                        for (c in chunks) {
                            if (dir == TransferDirection.Download)
                                repository.updateChunk(c.copy(downloadStatus = DownloadStatus.None))
                            else repository.updateChunk(c.copy(uploadStatus = UploadStatus.None))
                        }
                        if (dir == TransferDirection.Download)
                            repository.updateFile(file.copy(downloadStatus = DownloadStatus.None))
                        else
                            repository.updateFile(file.copy(uploadState = UploadState.None))

                        file.deleteCached()

                        val file2 = repository.fileById(fid)
                        if (file2 != null) {
                            val chunks2 = repository.fileChunks(fid)
                            if (!(chunks2.any { c ->
                                    if (dir == TransferDirection.Download) c.downloadStatus != DownloadStatus.None
                                    else c.uploadStatus != UploadStatus.None
                                } || (file2.uploadState != UploadState.None && dir == TransferDirection.Upload) ||
                                        (file2.downloadStatus != DownloadStatus.None && dir == TransferDirection.Download)))
                                iterations = 0
                            else
                                Log.w(
                                    "TransferViewModel",
                                    "Repeating transfer queue element deletion"
                                )
                        }
                    } else
                        Log.e("TransferViewModel", "File null")
                }
            }
        }
    }
}
