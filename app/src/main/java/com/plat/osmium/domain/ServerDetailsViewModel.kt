package com.plat.osmium.domain

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.plat.osmium.OsmiumApplication
import com.plat.osmium.db.DatabaseRepository
import com.plat.osmium.db.entity.Server
import kotlinx.coroutines.flow.Flow

class ServerDetailsViewModel(serverId: Int) : ViewModel() {
  private val repository: DatabaseRepository = OsmiumApplication.appInstance.databaseRepository
  val server: Flow<Server?> = repository.flowServerById(serverId)

  class Factory(private val serverId: Int) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      if (modelClass.isAssignableFrom(ServerDetailsViewModel::class.java)) {
        @Suppress("UNCHECKED_CAST") return ServerDetailsViewModel(serverId) as T
      }
      throw IllegalArgumentException("Unknown ViewModel class")
    }
  }
}