package com.plat.osmium.db

import android.content.Context
import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import com.plat.osmium.db.dao.DirectoryDao
import com.plat.osmium.db.dao.FileChunkDao
import com.plat.osmium.db.dao.FileDao
import com.plat.osmium.db.dao.ServerDao
import com.plat.osmium.db.dao.TransferQueueDao
import com.plat.osmium.db.entity.Directory
import com.plat.osmium.db.entity.File
import com.plat.osmium.db.entity.FileChunk
import com.plat.osmium.db.entity.Server
import com.plat.osmium.db.entity.TransferQueue


@Database(
  entities = [Directory::class, Server::class, File::class, FileChunk::class, TransferQueue::class],
  version = 1,
  exportSchema = false
)
@ColumnTypeConverters(Converters::class)
abstract class OsmiumDatabase : RoomDatabase() {
  abstract fun directoryDao(): DirectoryDao
  abstract fun serverDao(): ServerDao
  abstract fun fileChunkDao(): FileChunkDao
  abstract fun fileDao(): FileDao
  abstract fun transferQueueDao(): TransferQueueDao

  companion object {
    @Volatile
    private var INSTANCE: OsmiumDatabase? = null

    fun getDatabase(context: Context): OsmiumDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          OsmiumDatabase::class.java,
          "osmium_database"
        ).build()
        INSTANCE = instance
        instance
      }
    }
  }
}