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

class ServerDetailsViewModel(serverId: Int) : ViewModel() {
  enum class Filter {
    Image, Video, Audio, Document, Other
  }

  enum class Order{
    Name, NameAsc, Size, SizeAsc, DateAdded, DateAddedAsc
  }

  private val repository: DatabaseRepository = OsmiumApplication.appInstance.databaseRepository
  val server: Flow<Server?> = repository.flowServerById(serverId)
  val files: Flow<List<File>> = repository.flowFilesFromServer(serverId)

  private val _filters: MutableStateFlow<List<Filter>> =
    MutableStateFlow(
      listOf(Filter.Image,Filter.Video, Filter.Audio, Filter.Document, Filter.Other)
    )
  val filters: StateFlow<List<Filter>> = _filters.asStateFlow()

  private val _order: MutableStateFlow<Order> = MutableStateFlow(Order.Name)
  val order: StateFlow<Order> = _order.asStateFlow()

  private val _listView: MutableStateFlow<Boolean> = MutableStateFlow(false)
  val listView: StateFlow<Boolean> = _listView.asStateFlow()

  class Factory(private val serverId: Int) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      if (modelClass.isAssignableFrom(ServerDetailsViewModel::class.java)) {
        @Suppress("UNCHECKED_CAST") return ServerDetailsViewModel(serverId) as T
      }
      throw IllegalArgumentException("Unknown ViewModel class")
    }
  }
}