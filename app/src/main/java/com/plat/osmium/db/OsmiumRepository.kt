package com.plat.osmium.db

import androidx.annotation.WorkerThread
import com.plat.osmium.db.dao.DirectoryDao
import com.plat.osmium.db.dao.FileChunkDao
import com.plat.osmium.db.dao.FileDao
import com.plat.osmium.db.dao.ServerDao
import com.plat.osmium.db.dao.TransferQueueDao
import com.plat.osmium.db.entity.Directory
import com.plat.osmium.db.entity.Server
import com.plat.osmium.db.entity.TransferQueue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class OsmiumRepository(
  private val directoryDao: DirectoryDao,
  private val serverDao: ServerDao,
  private val transferQueueDao: TransferQueueDao,
  private val fileDao: FileDao,
  private val fileChunkDao: FileChunkDao
) {
  val allDirs: Flow<List<Directory>> = directoryDao.getAll()
  val allServers: Flow<List<Server>> = serverDao.getAll()
  val transferQueue: Flow<List<TransferQueue>> = transferQueueDao.getAll()

  @WorkerThread
  suspend fun getAllServers(): List<Server> = withContext(Dispatchers.IO) { serverDao.getAllNow() }

  @WorkerThread
  suspend fun insertDir(directory: Directory) = withContext(Dispatchers.IO) {
    directoryDao.insert(directory)
  }

  @WorkerThread
  suspend fun updateDir(directory: Directory) = withContext(Dispatchers.IO) {
    directoryDao.update(directory)
  }

  @WorkerThread
  suspend fun deleteDir(directory: Directory) = withContext(Dispatchers.IO) {
    directoryDao.delete(directory)
  }

  @WorkerThread
  suspend fun insertServer(server: Server) = withContext(Dispatchers.IO) {
    serverDao.insert(server)
  }

  @WorkerThread
  suspend fun updateServer(server: Server) = withContext(Dispatchers.IO) {
    serverDao.update(server)
  }

  @WorkerThread
  suspend fun deleteServer(server: Server) = withContext(Dispatchers.IO) {
    serverDao.delete(server)
  }

  @WorkerThread
  suspend fun serverById(id: Int): Server? = withContext(Dispatchers.IO) { serverDao.byId(id) }

  @WorkerThread
  fun flowServerById(id: Int): Flow<Server?> = serverDao.flowById(id)
}