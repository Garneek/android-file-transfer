package com.plat.osmium.utils

import android.os.Environment
import java.io.File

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