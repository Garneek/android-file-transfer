package com.plat.osmium.db

import android.content.Context
import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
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
        ).addCallback(object: Callback() {
          override suspend fun onOpen(connection: SQLiteConnection) {
            super.onOpen(connection)
            connection.execSQL("UPDATE file_chunk SET download_status = 'None' WHERE download_status = 'Downloading'")
            connection.execSQL("UPDATE file_chunk SET upload_status = 'None' WHERE upload_status = 'Uploading'")

            connection.execSQL("UPDATE file SET download_status = 'None'")
            connection.execSQL("UPDATE file_chunk SET download_status = 'None'")

            connection.execSQL("DELETE FROM file WHERE file.upload_state = 'None'")
          }
        }).build()
        INSTANCE = instance

        instance
      }
    }
  }
}