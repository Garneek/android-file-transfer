package com.plat.osmium.domain

import androidx.lifecycle.ViewModel
import com.plat.osmium.OsmiumApplication
import com.plat.osmium.db.OsmiumRepository
import com.plat.osmium.db.entity.Server
import kotlinx.coroutines.flow.Flow

class ServersListServersViewModel : ViewModel() {
  private val repository: OsmiumRepository = OsmiumApplication.appInstance.databaseRepository
  val servers: Flow<List<Server>> = repository.allServers
}

