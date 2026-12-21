package com.plat.osmium.db.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.ForeignKey
import androidx.room3.Index

@Entity
  (
    tableName = "directory",
    indices = [Index("id"), Index("server_id")],
    foreignKeys = [ForeignKey(
        entity = Server::class,
        parentColumns = arrayOf("id"),
        childColumns = arrayOf("server_id"),
        onDelete = ForeignKey.CASCADE
    )]
)
data class Directory(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  @ColumnInfo(name = "server_id") val serverId: Int? = null,
  @ColumnInfo(name = "path") val path: String,
)
