package com.plat.osmium.db

import androidx.annotation.WorkerThread
import com.plat.osmium.db.dao.DirectoryDao
import com.plat.osmium.db.dao.FileChunkDao
import com.plat.osmium.db.dao.FileDao
import com.plat.osmium.db.dao.ServerDao
import com.plat.osmium.db.dao.TransferQueueDao
import com.plat.osmium.db.dao.TransferQueueEntry
import com.plat.osmium.db.dao.TransferQueueVisualisationEntry
import com.plat.osmium.db.entity.Directory
import com.plat.osmium.db.entity.File
import com.plat.osmium.db.entity.FileChunk
import com.plat.osmium.db.entity.Server
import com.plat.osmium.db.entity.TransferQueue
import kotlinx.coroutines.flow.Flow

@WorkerThread
class DatabaseRepository(
    private val directoryDao: DirectoryDao,
    private val serverDao: ServerDao,
    private val transferQueueDao: TransferQueueDao,
    private val fileDao: FileDao,
    private val fileChunkDao: FileChunkDao
) {
    val allDirs: Flow<List<Directory>> = directoryDao.getAll()
    val allServers: Flow<List<Server>> = serverDao.getAll()
    val transferQueue: Flow<List<TransferQueue>> = transferQueueDao.getAll()
    val transferQueueFirstAvailable: Flow<TransferQueueEntry?> =
        transferQueueDao.getFirstAvailable()


    suspend fun insertDir(directory: Directory) = directoryDao.insert(directory)
    suspend fun updateDir(directory: Directory) = directoryDao.update(directory)
    suspend fun deleteDir(directory: Directory) = directoryDao.delete(directory)

    suspend fun getAllServers(): List<Server> = serverDao.getAllNow()
    suspend fun insertServer(server: Server) = serverDao.insert(server)
    suspend fun updateServer(server: Server) = serverDao.update(server)
    suspend fun deleteServer(server: Server) = serverDao.delete(server)


    fun flowServerById(id: Int): Flow<Server?> = serverDao.flowById(id)
    suspend fun serverById(id: Int): Server? = serverDao.byId(id)

    fun flowFilesFromServerUploaded(serverId: Int): Flow<List<File>> =
        fileDao.fromServerUploaded(serverId)

    fun flowFilesFromServer(serverId: Int): Flow<List<File>> = fileDao.fromServer(serverId)
    suspend fun filesFromServer(serverId: Int): List<File> = fileDao.fromServerNow(serverId)

    suspend fun insertFile(dbFile: File) = fileDao.insert(dbFile)
    suspend fun insertFiles(dbFiles: List<File>) = fileDao.insert(dbFiles)
    suspend fun insertChunks(chunks: List<FileChunk>) = fileChunkDao.insertList(chunks)
    suspend fun fileChunksNotDownloaded(fileId: String) = fileChunkDao.byFileIdNotDownloaded(fileId)


    suspend fun deleteTransferQueueElement(transferQueue: TransferQueue) =
        transferQueueDao.delete(transferQueue)

    suspend fun addToTransferQueue(transferQueue: TransferQueue) =
        transferQueueDao.insert(transferQueue)

    suspend fun addToTransferQueue(transferQueue: List<TransferQueue>) =
        transferQueueDao.insert(transferQueue)

    suspend fun fileChunks(fileId: String) = fileChunkDao.byFileId(fileId)
    suspend fun updateChunk(chunk: FileChunk) = fileChunkDao.update(chunk)

    suspend fun fileById(fileId: String) = fileDao.byId(fileId)
    suspend fun updateFile(file: File) = fileDao.update(file)
    suspend fun deleteFile(file: File) = fileDao.delete(file)

    fun getVisualisationList(): Flow<List<TransferQueueVisualisationEntry>> =
        transferQueueDao.getVisualisationList()

    suspend fun fileChunksNotDownloadedStrict(fileId: String) =
        fileChunkDao.byFileIdNotDownloadedStrict(fileId)
}