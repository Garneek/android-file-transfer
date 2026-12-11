package com.plat.osmium.net

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.annotation.WorkerThread
import androidx.lifecycle.asLiveData
import com.android.volley.AuthFailureError
import com.android.volley.Request
import com.android.volley.Request.Method
import com.android.volley.RequestQueue
import com.android.volley.Response
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.StringRequest
import com.plat.osmium.MainActivity
import com.plat.osmium.OsmiumApplication
import com.plat.osmium.db.OsmiumDatabase
import com.plat.osmium.db.OsmiumRepository
import com.plat.osmium.db.Server
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.Calendar
import kotlin.suspend


@Serializable
data class ServerMetadata(
  val name: String,
  val description: String,
  val host: String,
  val port: Int,
  val version: String,
  @SerialName("accepts-pushes")
  val acceptsPushes: Boolean,
  @SerialName("chunk-size")
  val chunkSize: Int
)


@WorkerThread
class NetworkManager {
  val queue: RequestQueue =
    RequestQueueManager.getInstance(OsmiumApplication.appInstance.applicationContext).requestQueue
  val databaseRepository: OsmiumRepository = OsmiumApplication.appInstance.databaseRepository

  fun pingServer(server: Server, externalScope: CoroutineScope) {
    val url = "http://${server.host}:${server.port}"
    val req = ProtectedRequest(
      Method.GET,
      url,
      server.password,
      { _ ->
        externalScope.launch {
          withContext(Dispatchers.IO) {
            val new = server.copy(lastPing = Calendar.getInstance().time, passwordValid = true)
            databaseRepository.updateServer(new)
          }
        }
      },
      { e ->
        if (e is AuthFailureError)
          externalScope.launch {
            withContext(Dispatchers.IO) {
              val new = server.copy(passwordValid = false)
              databaseRepository.updateServer(new)
            }
          }
      }
    )

    queue.add(req)
  }

  suspend fun pingServers(externalScope: CoroutineScope) {
    val servers: List<Server> = databaseRepository.getAllServers()

    for (server in servers) {
      pingServer(server, externalScope)
    }
  }
}