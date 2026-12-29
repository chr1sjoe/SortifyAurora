package com.sortify.aurora.engine

import com.sortify.aurora.R
import com.sortify.aurora.data.BatchDao
import com.sortify.aurora.data.MoveRecordEntity
import com.sortify.aurora.domain.RecordStatus
import com.sortify.aurora.fs.StorageRef
import com.sortify.aurora.util.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

class RecoveryManager(
    private val batchDao: BatchDao,
    private val gate: OperationGate
) {
    private val pathRecovery = PathRecovery(PathAccessOps) { id, status, message ->
        batchDao.updateRecord(id, status.name, message)
    }

    suspend fun recover(): Int = gate.withLock {
        withContext(NonCancellable + Dispatchers.IO) {
            batchDao.markInterrupted(System.currentTimeMillis())
            var resolved = 0
            for (record in batchDao.recordsWithStatus(RecordStatus.PENDING.name)) {
                if (StorageRef.isPath(record.sourceUri)) pathRecovery.resolvePending(record) else legacyRecord(record)
                resolved++
            }
            for (record in batchDao.recordsWithStatus(RecordStatus.COPIED.name)) {
                if (StorageRef.isPath(record.sourceUri)) pathRecovery.resolveCopied(record) else legacyRecord(record)
                resolved++
            }
            resolved
        }
    }

    private suspend fun legacyRecord(record: MoveRecordEntity) {
        batchDao.updateRecord(record.id, RecordStatus.FAILED.name, AppStrings.get(R.string.scan_legacy_location))
    }
}
