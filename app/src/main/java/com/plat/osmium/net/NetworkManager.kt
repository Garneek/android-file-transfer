package com.plat.osmium.net

import androidx.annotation.WorkerThread
import com.android.volley.AuthFailureError
import com.android.volley.Request.Method
import com.android.volley.RequestQueue
import com.android.volley.VolleyError
import com.plat.osmium.OsmiumApplication
import com.plat.osmium.db.OsmiumRepository
import com.plat.osmium.db.entity.Server
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

@WorkerThread
class NetworkManager {
  val queue: RequestQueue =
    RequestQueueManager.getInstance(OsmiumApplication.appInstance.applicationContext).requestQueue
  val databaseRepository: OsmiumRepository = OsmiumApplication.appInstance.databaseRepository

  fun suspendedRequest(
    server: Server,
    externalScope: CoroutineScope,
    method: Int = Method.GET,
    onError: suspend (VolleyError) -> Unit,
    onResult: suspend (ByteArray) -> Unit,
  ) {
    val url = "http://${server.host}:${server.port}"
    val req = ProtectedRequest(
      method,
      url,
      server.password,
      { r ->
        externalScope.launch {
          withContext(Dispatchers.IO) {
            onResult(r)
          }
        }
      },
      { e ->
        externalScope.launch {
          withContext(Dispatchers.IO) {
            onError(e)
          }
        }
      }
    )

    queue.add(req)
  }

  fun pingServer(server: Server, externalScope: CoroutineScope) {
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
}