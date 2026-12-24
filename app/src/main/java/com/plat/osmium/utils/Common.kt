package com.plat.osmium.utils

import com.plat.osmium.db.DatabaseRepository
import com.plat.osmium.db.entity.DownloadStatus
import com.plat.osmium.db.entity.FileChunk
import com.plat.osmium.db.entity.Server
import com.plat.osmium.db.entity.TransferDirection
import com.plat.osmium.db.entity.TransferQueue
import com.plat.osmium.db.entity.UploadState
import com.plat.osmium.domain.getFileSize
import java.io.File
import java.security.MessageDigest
import kotlin.io.encoding.Base64
import kotlin.random.Random

fun randomString(): String = Base64.UrlSafe.apply {
    withPadding(Base64.PaddingOption.ABSENT)
}.encode(Random.nextBytes(12))


fun digest(data: ByteArray): String =
    Base64.UrlSafe.encode(MessageDigest.getInstance("MD5").digest(data))

fun digest(data: ByteArray, path: String, offset: Long): String =
    digest(data + path.encodeToByteArray() + offset.toString().encodeToByteArray())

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

suspend fun List<com.plat.osmium.db.entity.File>.addToQueue(
    repository: DatabaseRepository,
    deleteLocal: Boolean = false
) {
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
            TransferDirection.Upload,
            deleteLocal
        )
    })
}