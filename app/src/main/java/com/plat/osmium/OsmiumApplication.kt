package com.plat.osmium

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.request.crossfade
import coil3.video.VideoFrameDecoder
import com.plat.osmium.db.OsmiumDatabase
import com.plat.osmium.db.OsmiumRepository
import com.plat.osmium.db.SettingsRepository
import com.plat.osmium.utils.Common
import com.plat.osmium.net.NetworkManager

// TODO:
// Password input switching keyboard when toggling visibility
// Nav animations
// flow to sf
// Textfieldstate
// File picker vm error, selectMode
// Coroutine Dispatchers.IO
  //inna nazwa dla repository?

class OsmiumApplication : Application(), SingletonImageLoader.Factory {
  val database by lazy { OsmiumDatabase.getDatabase(applicationContext) }
  

  val databaseRepository by lazy {
    OsmiumRepository(
      database.directoryDao(),
      database.serverDao(),
      database.transferQueueDao(),
      database.fileDao(),
      database.fileChunkDao()
    )
  }
  
  val settingsRepository by lazy { SettingsRepository(applicationContext) }
  val networkManager: NetworkManager by lazy { NetworkManager() }

  override fun newImageLoader(context: Context): ImageLoader {
    return ImageLoader.Builder(context).components {
      add(VideoFrameDecoder.Factory())
    }
      .crossfade(true)
      .build()
  }

  override fun onCreate() {
    SingletonImageLoader.setSafe { context ->
      ImageLoader.Builder(context)
        .crossfade(true)
        .build()
    }
    appInstance = this

    super.onCreate()
  }

  companion object {
    lateinit var appInstance: OsmiumApplication
  }
}