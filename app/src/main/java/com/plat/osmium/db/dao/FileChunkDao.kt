package com.plat.osmium.db.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import com.plat.osmium.db.entity.FileChunk
import kotlinx.coroutines.flow.Flow

@Dao
interface FileChunkDao {
    @Query("SELECT * FROM file_chunk")
    fun getAll(): Flow<List<FileChunk>>

    @Query("SELECT * FROM file_chunk")
    suspend fun getAllNow(): List<FileChunk>

    @Query("SELECT * FROM file_chunk WHERE hash = :hash")
    suspend fun byId(hash: String): FileChunk?

    @Query("SELECT * FROM file_chunk WHERE file_id = :fileId")
    suspend fun byFileId(fileId: String): List<FileChunk>

    @Query("SELECT * FROM file_chunk WHERE file_id = :fileId AND download_status = 'None'")
    suspend fun byFileIdNotDownloaded(fileId: String): List<FileChunk>

    @Query("SELECT * FROM file_chunk WHERE file_id = :fileId AND download_status <> 'Downloaded'")
    suspend fun byFileIdNotDownloadedStrict(fileId: String): List<FileChunk>

    @Update
    suspend fun update(fileChunk: FileChunk)

    @Insert
    suspend fun insert(fileChunk: FileChunk)

    @Insert
    suspend fun insertList(fileChunks: List<FileChunk>)

    @Delete
    suspend fun delete(fileChunk: FileChunk)
}