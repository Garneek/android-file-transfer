package com.plat.osmium.db.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import com.plat.osmium.db.entity.File
import kotlinx.coroutines.flow.Flow

@Dao
interface FileDao {
    @Query("SELECT * FROM file")
    fun getAll(): Flow<List<File>>

    @Query("SELECT * FROM file")
    suspend fun getAllNow(): List<File>

    @Query("SELECT * FROM file WHERE server_id = :serverId")
    fun fromServer(serverId: Int): Flow<List<File>>

    @Query("SELECT * FROM file WHERE server_id = :serverId AND upload_state = 'Uploaded'")
    fun fromServerUploaded(serverId: Int): Flow<List<File>>

    @Query("SELECT * FROM file WHERE server_id = :serverId")
    suspend fun fromServerNow(serverId: Int): List<File>


    @Query("SELECT * FROM file WHERE id = :fileId")
    suspend fun byId(fileId: String): File?

    @Update
    suspend fun update(file: File)

    @Insert
    suspend fun insert(file: File)

    @Insert
    suspend fun insert(files: List<File>)

    @Delete
    suspend fun delete(file: File)
}