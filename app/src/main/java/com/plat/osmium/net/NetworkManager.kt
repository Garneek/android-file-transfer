package com.plat.osmium.net

import android.util.Log
import androidx.annotation.WorkerThread
import com.android.volley.AuthFailureError
import com.android.volley.Request.Method
import com.android.volley.RequestQueue
import com.android.volley.VolleyError
import com.plat.osmium.OsmiumApplication
import com.plat.osmium.db.DatabaseRepository
import com.plat.osmium.db.dao.TransferQueueEntry
import com.plat.osmium.db.entity.DownloadStatus
import com.plat.osmium.db.entity.File
import com.plat.osmium.db.entity.FileChunk
import com.plat.osmium.db.entity.Server
import com.plat.osmium.db.entity.TransferDirection
import com.plat.osmium.db.entity.TransferQueue
import com.plat.osmium.db.entity.UploadState
import com.plat.osmium.db.entity.UploadStatus
import com.plat.osmium.utils.data
import com.plat.osmium.utils.deleteOnDevice
import com.plat.osmium.utils.thumbnailName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import java.util.ArrayDeque
import java.util.Calendar
import java.util.Queue
import kotlin.math.max
import kotlin.time.Duration.Companion.milliseconds

@WorkerThread
class NetworkManager {
    val tag: String = "NetworkManager"
    private val ctx = OsmiumApplication.appInstance.applicationContext

    private var requestingThumbnails: Boolean = false

    private var nRequests: Int = 0
    private val maxRequests: Int = 32

    private var cancelledId: Int = -2

    val queue: RequestQueue =
        RequestQueueManager.getInstance(OsmiumApplication.appInstance.applicationContext).requestQueue
    val databaseRepository: DatabaseRepository = OsmiumApplication.appInstance.databaseRepository

    private data class TimedPacketStatistic(
        val size: Long,
        val direction: TransferDirection,
        val timestamp: Long = Calendar.getInstance().time.time,
    )

    private val timedPackets: Queue<TimedPacketStatistic> = ArrayDeque()
    private val queueLock: Mutex = Mutex()

    suspend fun suspendedRequest(
        server: Server,
        externalScope: CoroutineScope,
        path: String = "",
        method: Int = Method.GET,
        body: ByteArray = byteArrayOf(),
        isJson: Boolean = false,
        transferQueueId: Int = -1,
        onError: suspend (VolleyError) -> Unit,
        onResult: suspend (ByteArray) -> Unit,
    ) {
        if (transferQueueId == cancelledId) return

        Log.i(tag, "Request to: ${server.host}:${server.port}${path} method: $method")

        val url = "http://${server.host}:${server.port}$path"

        if (body.size > 50) {
            queueLock.lock()
            timedPackets += TimedPacketStatistic(body.size.toLong(), TransferDirection.Upload)
            queueLock.unlock()
        }

        val req = ProtectedRequest(
            method,
            url,
            server.password,
            { r ->
                externalScope.launch {
                    withContext(Dispatchers.IO) {
                        onResult(r)
                        nRequests = max(0, nRequests - 1)

                        if (r.size > 50) {
                            queueLock.lock()
                            timedPackets += TimedPacketStatistic(
                                r.size.toLong(),
                                TransferDirection.Download
                            )
                            queueLock.unlock()
                        }
                    }
                }
            },
            { e ->
                externalScope.launch {
                    withContext(Dispatchers.IO) {
                        onError(e)
                        nRequests = max(0, nRequests - 1)
                    }
                }
            },
            body,
            isJson
        ).apply {
            tag = transferQueueId
        }

        nRequests++
        queue.add(req)
    }

    suspend fun pingServer(server: Server, externalScope: CoroutineScope) {
        suspendedRequest(
            server, externalScope,
            onError = { e ->
                if (e is AuthFailureError && server.passwordValid != false) {
                    val new = server.copy(passwordValid = false)
                    databaseRepository.updateServer(new)
                }
            }) { r ->
            val metadata = r.toServerMetadata()
            val new =
                if (metadata?.acceptsPushes == server.acceptsUploads)
                    server.copy(lastPing = Calendar.getInstance().time, passwordValid = true)
                else
                    server.copy(
                        lastPing = Calendar.getInstance().time,
                        passwordValid = true,
                        acceptsUploads = metadata?.acceptsPushes
                    )

            databaseRepository.updateServer(new)
        }
    }

    suspend fun pingServers(externalScope: CoroutineScope) {
        val servers: List<Server> = databaseRepository.getAllServers()

        for (server in servers) {
            pingServer(server, externalScope)
        }
    }

    suspend fun getFileData(server: Server, externalScope: CoroutineScope) {
        suspendedRequest(server, externalScope, path = "/files", onError = {}, onResult = { r ->
            val fl = r.toFileList()
            if (fl != null)
                for (file in fl) {
                    val dbFile: File = file.toDatabaseEntity(server)
                    val chunks: List<FileChunk> = file.toDatabaseFileChunks()
                    try {
                        databaseRepository.insertFile(dbFile)
                        databaseRepository.insertChunks(chunks)
                    } catch (e: Exception) {
                    }
                }
        })
    }

    private suspend fun updateTi(file: File) {
        databaseRepository.updateFile(
            file.copy(transferIndex = file.transferIndex + 1)
        )
    }

    suspend fun handleDownload(value: TransferQueueEntry, externalScope: CoroutineScope) {
        val server = databaseRepository.serverById(value.serverId) ?: return
        val fileEntry = databaseRepository.fileById(value.fileId) ?: return
        val chunks: List<FileChunk> = databaseRepository.fileChunksNotDownloaded(value.fileId)
        val file = FileManager(fileEntry)

        for (chunk in chunks) {
            suspend fun setStatus(downloadStatus: DownloadStatus) {
                databaseRepository.updateChunk(
                    chunk.copy(downloadStatus = downloadStatus)
                )
                updateTi(fileEntry)
            }
            if (nRequests >= maxRequests) {
                Log.d(tag, "Max requests reached $nRequests/$maxRequests")
                break
            }

            databaseRepository.updateChunk(
                chunk.copy(downloadStatus = DownloadStatus.Downloading)
            )

            suspendedRequest(
                server = server,
                externalScope = externalScope,
                path = "/files/${chunk.hash}",
                transferQueueId = value.tqId,
                onError = {
                    delay(500.milliseconds)
                    setStatus(DownloadStatus.None)
                }
            ) { r ->
                file.writeChunk(chunk, r)
                setStatus(DownloadStatus.Downloaded)
            }
        }
        if (chunks.isEmpty()) {
            val notDownloadedStrict = databaseRepository.fileChunksNotDownloadedStrict(value.fileId)
            if (notDownloadedStrict.isEmpty()) {
                if (fileEntry.downloadStatus == DownloadStatus.Downloading) {
                    file.finalize(server)

                    databaseRepository.deleteTransferQueueElement(
                        TransferQueue(
                            id = value.tqId,
                            fileId = value.fileId,
                            direction = value.direction,
                            deleteAfter = value.deleteAfter
                        )
                    )
                    databaseRepository.updateFile(
                        fileEntry.copy(
                            downloadStatus = DownloadStatus.Downloaded,
                            onDevicePath = java.io.File(
                                server.directory,
                                fileEntry.relativePath
                            ).path
                        )
                    )
                }
            }
        }
    }

    suspend fun handleUpload(value: TransferQueueEntry, externalScope: CoroutineScope) {
        val server = databaseRepository.serverById(value.serverId) ?: return
        val fileEntry = databaseRepository.fileById(value.fileId) ?: return
        val chunks: List<FileChunk> = databaseRepository.fileChunks(value.fileId)

        when (fileEntry.uploadState) {
            UploadState.None -> {
                val packet = fileEntry.toPacket(chunks)
                while (nRequests >= maxRequests)
                    delay(50.milliseconds)

                suspend fun markMetadataUploaded() {
                    databaseRepository.updateFile(
                        fileEntry.copy(
                            transferIndex = fileEntry.transferIndex + 1,
                            uploadState = UploadState.MetadataUploaded
                        )
                    )
                    Log.i(tag, "Metadata uploaded for file ${fileEntry.id}")
                }

                suspendedRequest(
                    server,
                    externalScope,
                    "/file",
                    Method.POST,
                    packet.toByteArray(),
                    true,
                    transferQueueId = value.tqId,
                    { e ->
                        if (e.networkResponse.statusCode == 409) markMetadataUploaded()
                        else {
                            delay(500.milliseconds)
                            updateTi(fileEntry)
                        }
                    }, { markMetadataUploaded() })

            }

            UploadState.MetadataUploaded -> {
                for (c in chunks.filter { x -> x.uploadStatus == UploadStatus.None }) {
                    if (nRequests >= maxRequests) {
                        Log.d(tag, "Max requests reached $nRequests/$maxRequests")
                        break
                    }
                    databaseRepository.updateChunk(c.copy(uploadStatus = UploadStatus.Uploading))
                    Log.d(tag, "Uploading chunk ${c.hash}")

                    val d: ByteArray
                    try {
                        d = c.data(fileEntry)
                    } catch (e: Exception) {
                        Log.e(
                            tag,
                            "Exception while loading file data e: ${e.message}. Deleting the file data"
                        )
                        databaseRepository.deleteFile(fileEntry)
                        return
                    }

                    suspendedRequest(
                        server,
                        externalScope,
                        "/files/${c.hash}",
                        Method.POST,
                        d,
                        false,
                        transferQueueId = value.tqId,
                        {
                            delay(500.milliseconds)
                            databaseRepository.updateChunk(c.copy(uploadStatus = UploadStatus.None))
                            updateTi(fileEntry)
                        }, {
                            databaseRepository.updateChunk(c.copy(uploadStatus = UploadStatus.Uploaded))
                            updateTi(fileEntry)
                        })
                }
                if (chunks.all { x -> x.uploadStatus == UploadStatus.Uploaded })
                    databaseRepository.updateFile(fileEntry.copy(uploadState = UploadState.Uploaded))
            }

            UploadState.Uploaded -> {
                databaseRepository.deleteTransferQueueElement(
                    TransferQueue(
                        value.tqId,
                        value.fileId,
                        value.direction,
                        value.deleteAfter,
                    )
                )
                if (value.deleteAfter)
                    fileEntry.deleteOnDevice(databaseRepository)
            }
        }

    }

    suspend fun handleTransferQueueEvent(
        value: TransferQueueEntry?,
        externalScope: CoroutineScope
    ) {
        Log.d(tag, "Handling tq entry ${value?.tqId}")
        if (value != null) {
            val dir = value.direction
            if (dir == TransferDirection.Download)
                handleDownload(value, externalScope)
            else
                handleUpload(value, externalScope)
        }
    }

    private suspend fun scheduleThumbnailDownload(
        server: Server,
        file: File,
        externalScope: CoroutineScope,
        localF: java.io.File = java.io.File(ctx.cacheDir, file.thumbnailName())
    ) {
        while (nRequests >= maxRequests) delay(50.milliseconds)

        suspendedRequest(
            server,
            externalScope,
            "/thumbnails/${file.id}",
            onError = {
                databaseRepository.updateFile(file.copy(noThumbnail = true))
            },
            onResult = { d ->
                localF.outputStream().use { it.write(d) }
                val uri = localF.path
                databaseRepository.updateFile(file.copy(thumbnailUri = uri))
            }
        )
    }

    suspend fun prepareThumbnails(
        server: Server,
        files: List<File>,
        externalScope: CoroutineScope
    ) {
        if (!requestingThumbnails) {
            requestingThumbnails = true
            for (f in files) {
                if (!f.noThumbnail) {
                    if (f.thumbnailUri == null) {
                        scheduleThumbnailDownload(server, f, externalScope)
                    } else {
                        val localF = java.io.File(ctx.cacheDir, f.thumbnailName())
                        if (!localF.exists()) scheduleThumbnailDownload(
                            server,
                            f,
                            externalScope,
                            localF
                        )
                    }
                }
            }
            requestingThumbnails = false
        }
    }

    data class SpeedStatistics(val upload: Float, val download: Float)

    suspend fun getTransferSpeed(): SpeedStatistics {
        val window = 15

        queueLock.lock()
        val now = Calendar.getInstance().time.time
        while (now - (timedPackets.peek()?.timestamp ?: now) >= window * 1000)
            timedPackets.poll()

        val pair = timedPackets.fold(Pair(0L, 0L)) { pair, packet ->
            when (packet.direction) {
                TransferDirection.Upload -> Pair(pair.first + packet.size, pair.second)
                TransferDirection.Download -> Pair(pair.first, pair.second + packet.size)
            }
        }
        queueLock.unlock()

        return SpeedStatistics(
            pair.first.toFloat() / window.toFloat(),
            pair.second.toFloat() / window.toFloat()
        )
    }

    fun cancelRequests(tqId: Int) {
        cancelledId = tqId
        queue.cancelAll { r -> r.tag.equals(tqId) }
        nRequests = 0
    }

    suspend fun fileDataFromAllServers(externalScope: CoroutineScope){
        val servers = databaseRepository.getAllServers()
        servers.forEach { x -> getFileData(x, externalScope) }
    }

}

