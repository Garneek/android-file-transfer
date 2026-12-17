package com.plat.osmium.db.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import com.plat.osmium.db.entity.TransferQueue
import kotlinx.coroutines.flow.Flow

@Dao
interface TransferQueueDao {
    @Query("SELECT * FROM transfer_queue ORDER BY id ASC LIMIT 1")
    fun getFirst(): Flow<TransferQueue?>

    @Query("SELECT * FROM transfer_queue")
    fun getAll(): Flow<List<TransferQueue>>

    @Query("SELECT * FROM transfer_queue")
    suspend fun getAllNow(): List<TransferQueue>

    @Query("SELECT * FROM transfer_queue WHERE id = :id")
    suspend fun byId(id: Int): TransferQueue?

    @Update
    suspend fun update(transferQueue: TransferQueue)

    @Insert
    suspend fun insert(transferQueue: TransferQueue)

    @Delete
    suspend fun delete(transferQueue: TransferQueue)
}