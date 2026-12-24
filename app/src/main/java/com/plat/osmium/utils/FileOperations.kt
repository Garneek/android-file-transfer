package com.plat.osmium.utils

import android.os.Environment
import com.plat.osmium.OsmiumApplication
import com.plat.osmium.db.DatabaseRepository
import com.plat.osmium.db.entity.DownloadStatus
import com.plat.osmium.db.entity.FileChunk
import com.plat.osmium.db.entity.UploadStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile

fun defaultDir(): File = File(Environment.getExternalStorageDirectory().absolutePath)

enum class FileType {
    Audio, Video, Image, Other
}

fun com.plat.osmium.db.entity.File.type(): FileType =
    when (this.relativePath.substringAfterLast('.')) {
        "png", "bmp", "jpg", "webp", "jpeg" -> FileType.Image
        "webm", "mp4", "mkv" -> FileType.Video
        "mp3", "opus", "wav", "flac", "aac", "ogg" -> FileType.Audio
        else -> FileType.Other
    }

fun com.plat.osmium.db.entity.File.thumbnailName() =
    id + when (type()) {
        FileType.Audio -> ".opus"
        FileType.Video -> ".mp4"
        FileType.Image -> ".jpg"
        else -> ""
    }

suspend fun com.plat.osmium.db.entity.File.getChunks(): List<FileChunk> =
    withContext(Dispatchers.IO) {
        if (onDevicePath == null) listOf()
        else
            File(onDevicePath).inputStream().buffered().run {
                flow {
                    var offset = 0L
                    val ba = ByteArray(chunkSize.toInt())
                    var n = read(ba)
                    while (n > 0) {
                        val hash =
                            digest(
                                if (n.toLong() != chunkSize) ba.slice(0..<n).toByteArray() else ba,
                                relativePath,
                                offset
                            )

                        emit(
                            FileChunk(
                                hash,
                                id,
                                offset,
                                n.toLong(),
                                DownloadStatus.Downloaded,
                                UploadStatus.None
                            )
                        )

                        offset += n
                        n = read(ba)
                    }
                }.flowOn(Dispatchers.IO).toList()
            }
    }

fun FileChunk.data(file: com.plat.osmium.db.entity.File): ByteArray =
    RandomAccessFile(file.onDevicePath, "r").run {
        seek(offset)
        val ba = ByteArray(size!!.toInt())
        read(ba, 0, size.toInt())
        ba
    }

suspend fun com.plat.osmium.db.entity.File.deleteOnDevice(repository: DatabaseRepository) {
    if (onDevicePath != null) {
        val f = File(onDevicePath)
        f.delete()
        val chunks = repository.fileChunks(id)
        repository.updateFile(
            this.copy(
                downloadStatus = DownloadStatus.None,
                onDevicePath = null,
                thumbnailUri = null,
            )
        )
        for (c in chunks) {
            repository.updateChunk(c.copy(downloadStatus = DownloadStatus.None))
        }
    }
}

fun com.plat.osmium.db.entity.File.deleteCached() {
    val ctx = OsmiumApplication.appInstance.applicationContext
    val f = File(ctx.filesDir.path, id)
    f.delete()
}

fun getFilesInDirectory(path: String): List<File> {
    val f = File(path)
    return f.listFiles()?.asList()?.filter { x -> x.isFile } ?: listOf()
}