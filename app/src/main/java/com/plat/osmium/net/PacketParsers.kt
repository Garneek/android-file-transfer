package com.plat.osmium.net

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
  val chunkSize: Int,
  val chunks: List<ChunkPacket>
)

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


fun List<FilePacket>.toByteArray(): ByteArray =
  Json.encodeToString(this).encodeToByteArray()

