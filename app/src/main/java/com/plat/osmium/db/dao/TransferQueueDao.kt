package com.plat.osmium.db.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import com.plat.osmium.db.entity.DownloadStatus
import com.plat.osmium.db.entity.TransferDirection
import com.plat.osmium.db.entity.TransferQueue
import com.plat.osmium.db.entity.UploadState
import kotlinx.coroutines.flow.Flow

data class TransferQueueEntry(
    val direction: TransferDirection,
    val tqId: Int,
    val fileId: String,
    val serverId: Int,
    val serverHost: String,
    val serverPort: Int,
    val serverPassword: String,
    val fileRelativePath: String,
    val transferIndex: Int,
    val deleteAfter: Boolean
)

data class TransferQueueVisualisationEntry(
    val id: Int,
    val direction: TransferDirection,
    val serverName: String,
    val size: Long,
    val sizeDownloaded: Long,
    val downloadStatus: DownloadStatus,
    val uploadState: UploadState,
    val relativePath: String,
    val isOnline: Boolean,
    val fileId: String
)

@Dao
interface TransferQueueDao {
    @Query("""
        SELECT tq.id as id,
            tq.direction as direction,
            s.name as serverName,
            f.file_size as size,
            f.chunk_size * IFNULL(COUNT(c.hash), 0) as sizeDownloaded,
            f.download_status as downloadStatus,
            f.upload_state as uploadState,
            f.relative_path as relativePath,
            ((strftime('%s', 'now') * 1000) - s.last_ping < 60000) as isOnline,
            f.id as fileId
        FROM transfer_queue AS tq
            JOIN file AS f ON f.id = tq.file_id
            JOIN server AS s ON f.server_id = s.id
            LEFT JOIN file_chunk AS c ON c.file_id = f.id AND (
                (tq.direction = 'Upload' AND c.upload_status = 'Uploaded') OR
                (tq.direction = 'Download' AND c.download_status = 'Downloaded'))
        GROUP BY tq.id
        ORDER BY tq.id ASC
    """)
    fun getVisualisationList(): Flow<List<TransferQueueVisualisationEntry>>
    @Query("SELECT * FROM transfer_queue ORDER BY id ASC LIMIT 1")
    fun getFirst(): Flow<TransferQueue?>

    @Query("SELECT * FROM transfer_queue")
    fun getAll(): Flow<List<TransferQueue>>

    @Query("SELECT * FROM transfer_queue")
    suspend fun getAllNow(): List<TransferQueue>

    @Query("SELECT * FROM transfer_queue WHERE id = :id")
    suspend fun byId(id: Int): TransferQueue?

    @Query("""
        SELECT tq.direction, 
            tq.id as tqId, 
            f.id as fileId, 
            s.id as serverId,
            s.host as serverHost, 
            s.port as serverPort, 
            s.password as serverPassword, 
            f.relative_path as fileRelativePath,
            f.transfer_index as transferIndex,
            tq.delete_after as deleteAfter
            FROM transfer_queue AS tq
            JOIN file AS f ON f.id = tq.file_id
            JOIN server AS s ON f.server_id = s.id
            WHERE (strftime('%s', 'now') * 1000) - s.last_ping < 60000
            ORDER BY tq.id ASC LIMIT 1
    """)
    fun getFirstAvailable(): Flow<TransferQueueEntry?>



    @Update
    suspend fun update(transferQueue: TransferQueue)

    @Insert
    suspend fun insert(transferQueue: TransferQueue)

    @Insert
    suspend fun insert(transferQueue: List<TransferQueue>)
    @Delete
    suspend fun delete(transferQueue: TransferQueue)
}