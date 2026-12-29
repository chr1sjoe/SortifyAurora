package com.sortify.aurora.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "watched_location")
data class WatchedLocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val treeUri: String,
    val displayPath: String,
    val addedAt: Long,
    val lastScanAt: Long? = null,
    val lastFileCount: Int = 0,
    val lastFolderCount: Int = 0,
    val lastTotalBytes: Long = 0
)

@Entity(tableName = "organize_batch")
data class OrganizeBatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val locationId: Long,
    val rootName: String,
    val startedAt: Long,
    val finishedAt: Long? = null,
    val state: String,
    val plannedCount: Int
)

@Entity(tableName = "move_record", indices = [Index("batchId")])
data class MoveRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val batchId: Long,
    val action: String,
    val status: String,
    val sourceUri: String,
    val sourceName: String,
    val sourceDir: String,
    val sourceMime: String,
    val sizeBytes: Long,
    val destUri: String?,
    val destDir: String,
    val destName: String?,
    val message: String?,
    val createdAt: Long
)


@Dao
interface LocationDao {
    @Query("SELECT * FROM watched_location ORDER BY addedAt ASC")
    fun observeAll(): Flow<List<WatchedLocationEntity>>

    @Query("SELECT * FROM watched_location WHERE id = :id")
    suspend fun getById(id: Long): WatchedLocationEntity?

    @Query("SELECT * FROM watched_location WHERE treeUri = :treeUri LIMIT 1")
    suspend fun getByUri(treeUri: String): WatchedLocationEntity?

    @Insert
    suspend fun insert(location: WatchedLocationEntity): Long

    @Query(
        "UPDATE watched_location SET lastScanAt = :scannedAt, lastFileCount = :files, " +
            "lastFolderCount = :folders, lastTotalBytes = :bytes WHERE id = :id"
    )
    suspend fun updateScan(id: Long, scannedAt: Long, files: Int, folders: Int, bytes: Long)

    @Query("DELETE FROM watched_location WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface BatchDao {
    @Insert
    suspend fun insertBatch(batch: OrganizeBatchEntity): Long

    @Query("SELECT * FROM organize_batch WHERE id = :id")
    suspend fun getBatch(id: Long): OrganizeBatchEntity?

    @Query("UPDATE organize_batch SET state = :state, finishedAt = :finishedAt WHERE id = :id")
    suspend fun finishBatch(id: Long, state: String, finishedAt: Long)

    @Query("UPDATE organize_batch SET state = 'INTERRUPTED', finishedAt = :now WHERE state = 'RUNNING'")
    suspend fun markInterrupted(now: Long)

    @Query("SELECT * FROM organize_batch ORDER BY startedAt DESC")
    fun observeBatches(): Flow<List<OrganizeBatchEntity>>

    @Insert
    suspend fun insertRecord(record: MoveRecordEntity): Long

    @Query("UPDATE move_record SET status = :status, message = :message WHERE id = :id")
    suspend fun updateRecord(id: Long, status: String, message: String?)

    @Query("UPDATE move_record SET destUri = :destUri WHERE id = :id")
    suspend fun updateRecordDest(id: Long, destUri: String)

    @Query(
        "SELECT * FROM move_record WHERE batchId = :batchId " +
            "AND status IN ('DONE', 'PARTIAL') ORDER BY id DESC"
    )
    suspend fun recordsToUndo(batchId: Long): List<MoveRecordEntity>

    @Query("SELECT * FROM move_record WHERE status = :status ORDER BY id ASC")
    suspend fun recordsWithStatus(status: String): List<MoveRecordEntity>

    @Query("SELECT * FROM move_record WHERE batchId = :batchId ORDER BY id ASC")
    fun observeRecords(batchId: Long): Flow<List<MoveRecordEntity>>

}

@Database(
    entities = [WatchedLocationEntity::class, OrganizeBatchEntity::class, MoveRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun locationDao(): LocationDao
    abstract fun batchDao(): BatchDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "sortify.db")
                .build()
    }
}
