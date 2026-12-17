package com.plat.osmium.domain

import androidx.lifecycle.ViewModel
import com.plat.osmium.OsmiumApplication
import com.plat.osmium.db.DatabaseRepository
import com.plat.osmium.db.entity.TransferQueue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class RichTransferQueueEntity(val tmp: Int = 0)
suspend fun enrichTransferQueueList(v: List<TransferQueue>): List<RichTransferQueueEntity> =
  v.map{_ -> RichTransferQueueEntity()}


class TransferQueueViewModel : ViewModel() {
  private val repository: DatabaseRepository = OsmiumApplication.appInstance.databaseRepository

  val transferQueue: Flow<List<RichTransferQueueEntity>> = repository.transferQueue.map(::enrichTransferQueueList)

  fun cancelTransfer(entry: RichTransferQueueEntity){}
  fun cancelAll(){}
}