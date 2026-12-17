package com.plat.osmium.domain

import androidx.lifecycle.ViewModel
import com.plat.osmium.OsmiumApplication
import com.plat.osmium.db.DatabaseRepository
import com.plat.osmium.db.entity.Server
import kotlinx.coroutines.flow.Flow

class ServersListServersViewModel : ViewModel() {
  private val repository: DatabaseRepository = OsmiumApplication.appInstance.databaseRepository
  val servers: Flow<List<Server>> = repository.allServers
}

