package com.plat.osmium.net

import com.plat.osmium.db.entity.DownloadStatus
import com.plat.osmium.db.entity.File
import com.plat.osmium.db.entity.FileChunk
import com.plat.osmium.db.entity.Server
import com.plat.osmium.db.entity.UploadState
import com.plat.osmium.db.entity.UploadStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ServerMetadata(
    val name: String,
    val description: String,
    val host: String,
    val port: Int,
    val version: String,
    @SerialName("accepts-pushes")
    val acceptsPushes: Boolean,
    @SerialName("chunk-size")
    val chunkSize: Int
)

@Serializable
data class ChunkPacket(
    val id: String,
    val offset: Long,
)

@Serializable
data class FilePacket(
    val id: String,
    val name: String,
    val size: Long,
    @SerialName("chunk-n")
    val chunkN: Int,
    @SerialName("chunk-size")
    val chunkSize: Long,
    val chunks: List<ChunkPacket>
)

fun FileChunk.toPacket() = ChunkPacket(hash, offset)

fun File.toPacket(chunks: List<FileChunk>) =
    FilePacket(
        id, relativePath, size, chunkN, chunkSize, chunks = chunks.map { v -> v.toPacket() }
    )

fun FilePacket.toDatabaseEntity(
    server: Server,
    isDownloaded: Boolean = false,
    uploadState: UploadState = UploadState.Uploaded
): File = File(
    id = this.id,
    serverId = server.id,
    relativePath = this.name,
    size = this.size,
    chunkN = this.chunkN,
    chunkSize = this.chunkSize,
    thumbnailUri = null,
    downloadStatus = if (isDownloaded) DownloadStatus.Downloaded else DownloadStatus.None,
    uploadState = uploadState
)

fun FilePacket.toDatabaseFileChunks(
    downloadStatus: DownloadStatus = DownloadStatus.None,
    uploadStatus: UploadStatus = UploadStatus.Uploaded,
): List<FileChunk> = this.chunks.map { chunk ->
    FileChunk(
        hash = chunk.id,
        fileId = this.id,
        offset = chunk.offset,
        size = null,
        downloadStatus = downloadStatus,
        uploadStatus = uploadStatus
    )
}

fun ByteArray.toServerMetadata(): ServerMetadata? =
    try {
        Json.decodeFromString<ServerMetadata>(this.decodeToString())
    } catch (_: Exception) {
        null
    }

fun ByteArray.toFileList(): List<FilePacket>? =
    try {
        Json.decodeFromString(this.decodeToString())
    } catch (_: Exception) {
        null
    }

fun ByteArray.toFile(): FilePacket? =
    try {
        Json.decodeFromString(this.decodeToString())
    } catch (_: Exception) {
        null
    }

fun List<FilePacket>.toByteArray(): ByteArray =
    Json.encodeToString(this).encodeToByteArray()

fun FilePacket.toByteArray(): ByteArray =
    Json.encodeToString(this).encodeToByteArray()