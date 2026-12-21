package com.plat.osmium.net

import android.util.Log
import com.plat.osmium.OsmiumApplication
import com.plat.osmium.db.entity.FileChunk
import com.plat.osmium.db.entity.Server
import com.plat.osmium.utils.defaultDir
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile

class FileManager(private val file: com.plat.osmium.db.entity.File) {
    val tag: String = "FileManager"
    private val ctx = OsmiumApplication.appInstance.applicationContext

    suspend fun writeChunk(chunk: FileChunk, data: ByteArray) =
        withContext(Dispatchers.IO) {
            Log.i(tag, "Received chunk at offset ${chunk.offset}")
            try {
                val f = RandomAccessFile(ctx.filesDir.path + "/" + file.id, "rw")
                f.seek(chunk.offset)
                f.write(data)
                f.close()

            } catch (e: Exception) {
                Log.e(tag, "Could not write chunk: ${e.message}")
            }
        }

    suspend fun finalize(server: Server) =
        withContext(Dispatchers.IO) {
            Log.i(tag, "Finalizing file transfer to ${server.directory}")

            val f = File(server.directory ?: (defaultDir().path + "/Download"), file.relativePath)
            f.createNewFile()

            ctx.openFileInput(file.id).use { reader ->
                f.outputStream().use { writer ->
                    reader.copyTo(writer)
                }
            }

            ctx.deleteFile(file.id)
        }
}