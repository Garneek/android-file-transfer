package com.plat.osmium.utils

import android.os.Environment
import com.plat.osmium.db.entity.DownloadStatus
import com.plat.osmium.db.entity.FileChunk
import com.plat.osmium.db.entity.UploadStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import kotlin.io.encoding.Base64
import kotlin.random.Random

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

fun randomString(): String = Base64.UrlSafe.apply {
    withPadding(Base64.PaddingOption.ABSENT)
}.encode(Random.nextBytes(12))


private fun digest(data: ByteArray, path: String, offset: Long): String {
    val md = MessageDigest.getInstance("MD5")
    val digest = md.digest(data + path.encodeToByteArray() + offset.toString().encodeToByteArray())
    return Base64.UrlSafe.encode(digest)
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