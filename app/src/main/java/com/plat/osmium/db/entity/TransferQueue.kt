package com.plat.osmium.db.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

enum class TransferDirection {
    Upload, Download
}

@Entity(
    indices = [Index("id"), Index("file_id")],
    tableName = "transfer_queue",
    foreignKeys = [ForeignKey(
        entity = File::class,
        parentColumns = arrayOf("id"),
        childColumns = arrayOf("file_id"),
        onDelete = ForeignKey.CASCADE
    )]
)
data class TransferQueue(
    @PrimaryKey(autoGenerate = true) val id: Int,
    @ColumnInfo(name = "file_id") val fileId: String,
    @ColumnInfo(name = "direction") val direction: TransferDirection,
    @ColumnInfo(name = "delete_after") val deleteAfter: Boolean = false,
)