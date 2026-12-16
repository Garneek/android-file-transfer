package com.plat.osmium.db.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey

enum class TransferDirection{
  Upload, Download
}

@Entity(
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
    @ColumnInfo(name="direction") val direction: TransferDirection,
)