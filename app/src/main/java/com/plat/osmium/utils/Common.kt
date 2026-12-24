package com.plat.osmium.utils

import android.os.Environment
import com.plat.osmium.db.DatabaseRepository
import com.plat.osmium.db.entity.DownloadStatus
import com.plat.osmium.db.entity.FileChunk
import com.plat.osmium.db.entity.Server
import com.plat.osmium.db.entity.TransferDirection
import com.plat.osmium.db.entity.TransferQueue
import com.plat.osmium.db.entity.UploadState
import com.plat.osmium.db.entity.UploadStatus
import com.plat.osmium.domain.getFileSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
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


fun digest(data: ByteArray): String =
    Base64.UrlSafe.encode(MessageDigest.getInstance("MD5").digest(data))

private fun digest(data: ByteArray, path: String, offset: Long): String =
    digest(data + path.encodeToByteArray() + offset.toString().encodeToByteArray())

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
        read(ba, 0, size!!.toInt())
        ba
    }

fun File.toDatabaseEntry(server: Server): com.plat.osmium.db.entity.File =
    com.plat.osmium.db.entity.File(
        randomString(),
        server.id,
        relativePath = name,
        size = getFileSize(this),
        chunkN = 0,
        chunkSize = 524288,
        thumbnailUri = path,
        downloadStatus = DownloadStatus.Downloaded,
        uploadState = UploadState.None,
        transferIndex = 0,
        onDevicePath = path
    )

fun List<File>.toDatabaseEntries(server: Server): List<com.plat.osmium.db.entity.File> =
    map { f -> f.toDatabaseEntry(server) }

suspend fun com.plat.osmium.db.entity.File.addToQueue(repository: DatabaseRepository) {
    val fileChunks = getChunks()
    val f = copy(chunkN = fileChunks.size)

    repository.insertFile(this)
    repository.insertChunks(fileChunks)
    repository.addToTransferQueue(
        TransferQueue(
            0,
            id,
            TransferDirection.Upload
        )
    )
}

suspend fun List<com.plat.osmium.db.entity.File>.addToQueue(repository: DatabaseRepository) {
    val fileChunks = map { v -> v.getChunks() }
    val files = mapIndexed { idx, f -> f.copy(chunkN = fileChunks[idx].size) }
    val allChunks =
        fileChunks.fold<List<FileChunk>, List<FileChunk>>(listOf()) { l, v -> l + v }

    repository.insertFiles(files)
    repository.insertChunks(allChunks)
    repository.addToTransferQueue(files.map { f ->
        TransferQueue(
            0,
            f.id,
            TransferDirection.Upload
        )
    })
}