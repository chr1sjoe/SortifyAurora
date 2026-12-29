package com.sortify.aurora.engine

import com.sortify.aurora.R
import com.sortify.aurora.data.BatchDao
import com.sortify.aurora.data.LocationDao
import com.sortify.aurora.domain.BatchState
import com.sortify.aurora.domain.OrganizeAction
import com.sortify.aurora.domain.RecordStatus
import com.sortify.aurora.fs.StorageRef
import com.sortify.aurora.util.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

class PathUndo(
    private val batchDao: BatchDao,
    private val locationDao: LocationDao,
    private val gate: OperationGate,
    private val ops: PathFileOps = PathAccessOps
) {
    private suspend fun organizeRootOf(locationId: Long, rootName: String): String? {
        val root = rootName.trim('/')
        if (root.isEmpty()) return null
        val locationRoot = locationDao.getById(locationId)?.treeUri?.let { StorageRef.pathOf(it) } ?: return null
        return "$locationRoot/$root"
    }

    companion object {
        internal fun removeEmptyFolders(ops: PathFileOps, destDirs: Collection<String>, organizeRoot: String) {
            for (start in destDirs.toSet()) {
                var dir = start
                while (dir == organizeRoot || dir.startsWith("$organizeRoot/")) {
                    if (!ops.deleteEmptyDir(dir)) break
                    if (dir == organizeRoot) break
                    dir = dir.substringBeforeLast('/', "")
                }
            }
        }
    }

    suspend fun undoIfPath(batchId: Long): UndoResult? = gate.withLock {
        withContext(NonCancellable + Dispatchers.IO) {
            val batch = batchDao.getBatch(batchId) ?: return@withContext null
            val records = batchDao.recordsToUndo(batchId)
            if (records.none { StorageRef.isPath(it.sourceUri) }) return@withContext null
            if (batch.state == BatchState.RUNNING.name) error(AppStrings.get(R.string.eng_organize_running))
            if (batch.state == BatchState.UNDONE.name) error(AppStrings.get(R.string.eng_batch_already_undone))

            val mover = PathMover(ops, BatchMoveJournal(batchDao, batchId, OrganizeAction.MOVE))
            val taken = HashMap<String, MutableSet<String>>()
            val messages = ArrayList<String>()
            var restored = 0
            var copiesRemoved = 0
            var failed = 0
            for (record in records) {
                val copyPath = record.destUri?.let { StorageRef.pathOf(it) }
                if (copyPath == null) {
                    failed++
                    messages += AppStrings.get(R.string.pm_missing_copy)
                    continue
                }
                if (record.action == OrganizeAction.COPY.name) {
                    if (ops.delete(copyPath)) {
                        copiesRemoved++
                        batchDao.updateRecord(record.id, RecordStatus.UNDONE.name, null)
                    } else {
                        failed++
                        batchDao.updateRecord(record.id, record.status, AppStrings.get(R.string.pm_copy_failed))
                    }
                    continue
                }
                val sourcePath = StorageRef.pathOf(record.sourceUri) ?: continue
                val originalDir = sourcePath.substringBeforeLast('/')
                val names = taken.getOrPut(originalDir) { ops.listNames(originalDir).toMutableSet() }
                val outcome = mover.restore(copyPath, record.sizeBytes, originalDir, record.sourceName, names)
                if (outcome.status == RecordStatus.UNDONE) {
                    restored++
                    batchDao.updateRecord(record.id, RecordStatus.UNDONE.name, null)
                } else {
                    failed++
                    batchDao.updateRecord(record.id, record.status, outcome.message)
                }
                outcome.message?.let { messages += it }
            }
            val organizeRoot = organizeRootOf(batch.locationId, batch.rootName)
            if (organizeRoot != null) removeEmptyFolders(ops, records.mapNotNull { it.destDir }, organizeRoot)
            val state = if (failed == 0) BatchState.UNDONE else BatchState.UNDO_PARTIAL
            batchDao.finishBatch(batchId, state.name, System.currentTimeMillis())
            UndoResult(batchId, state, restored, copiesRemoved, failed, messages)
        }
    }
}
