package com.plat.osmium.db.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey


enum class UploadState {
    None, MetadataUploaded, Uploaded
}

@Entity(
    tableName = "file",
    indices = [Index("id"), Index("server_id")],
    foreignKeys = [ForeignKey(
        entity = Server::class,
        parentColumns = arrayOf("id"),
        childColumns = arrayOf("server_id"),
        onDelete = ForeignKey.CASCADE
    )]
)
data class File(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "server_id") val serverId: Int,
    @ColumnInfo(name = "relative_path") val relativePath: String,
    @ColumnInfo(name = "file_size") val size: Long,
    @ColumnInfo(name = "chunk_n") val chunkN: Int,
    @ColumnInfo(name = "chunk_size") val chunkSize: Long,
    @ColumnInfo(name = "thumbnail_uri") val thumbnailUri: String?,
    @ColumnInfo(name = "download_status") val downloadStatus: DownloadStatus,
    @ColumnInfo(name = "upload_state") val uploadState: UploadState,
    @ColumnInfo(name = "transfer_index") val transferIndex: Int = 0,
    @ColumnInfo(name = "on_device_path") val onDevicePath: String? = null,
    @ColumnInfo(name = "no_thumbnail") val noThumbnail: Boolean = false,
)