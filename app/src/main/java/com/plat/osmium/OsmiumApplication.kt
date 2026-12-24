package com.plat.osmium

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.request.crossfade
import coil3.video.VideoFrameDecoder
import com.plat.osmium.db.OsmiumDatabase
import com.plat.osmium.db.DatabaseRepository
import com.plat.osmium.db.SettingsRepository
import com.plat.osmium.net.NetworkManager
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

// TODO:
// Password input switching keyboard when toggling visibility
// Nav animations
// File picker vm error, selectMode

// when loading directory failing to call close


class OsmiumApplication : Application(), SingletonImageLoader.Factory {
    val database by lazy { OsmiumDatabase.getDatabase(applicationContext) }

    val databaseRepository by lazy {
        DatabaseRepository(
            database.directoryDao(),
            database.serverDao(),
            database.transferQueueDao(),
            database.fileDao(),
            database.fileChunkDao()
        )
    }

    val settingsRepository by lazy { SettingsRepository(applicationContext) }
    val networkManager: NetworkManager by lazy { NetworkManager() }
    var networkJob: Job? = null

    override fun newImageLoader(context: Context): ImageLoader {
        return ImageLoader.Builder(context).components {
            add(VideoFrameDecoder.Factory())
        }
            .crossfade(true)
            .build()
    }

    @OptIn(DelicateCoroutinesApi::class)
    override fun onCreate() {
        SingletonImageLoader.setSafe { context ->
            ImageLoader.Builder(context)
                .crossfade(true)
                .build()
        }
        appInstance = this

        networkJob = GlobalScope.launch(Dispatchers.IO) {
            // Ping servers
            launch {
                while (true) {
                    networkManager.pingServers(this)
                    delay(45.seconds)
                }
            }

            launch{
                while(true){
                    networkManager.fileDataFromAllServers(this)
                    delay(15.seconds)
                }
            }

            databaseRepository.transferQueueFirstAvailable.collect { value ->
                networkManager.handleTransferQueueEvent(value, this)
            }
        }

        super.onCreate()
    }

    companion object {
        lateinit var appInstance: OsmiumApplication
    }
}