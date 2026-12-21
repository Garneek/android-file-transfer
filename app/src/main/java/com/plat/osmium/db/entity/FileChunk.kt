package com.plat.osmium.db.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

enum class DownloadStatus{
    Downloaded, Downloading, None
}
enum class UploadStatus{
    Uploaded, Uploading, None
}

@Entity(
    indices = [Index("hash"), Index("file_id")],
    tableName = "file_chunk",
    foreignKeys = [ForeignKey(
        entity = File::class,
        parentColumns = arrayOf("id"),
        childColumns = arrayOf("file_id"),
        onDelete = ForeignKey.CASCADE
    )]
)
data class FileChunk(
    @PrimaryKey val hash: String,
    @ColumnInfo(name = "file_id") val fileId: String,
    @ColumnInfo(name = "offset") val offset: Long,
    @ColumnInfo(name = "size") val size: Long?,
    @ColumnInfo(name = "download_status") val downloadStatus: DownloadStatus,
    @ColumnInfo(name = "upload_status") val uploadStatus: UploadStatus,
)
