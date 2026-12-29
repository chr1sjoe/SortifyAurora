package com.sortify.aurora.engine

import com.sortify.aurora.R
import com.sortify.aurora.data.BatchDao
import com.sortify.aurora.data.MoveRecordEntity
import com.sortify.aurora.data.OrganizeBatchEntity
import com.sortify.aurora.domain.BatchState
import com.sortify.aurora.domain.OrganizeAction
import com.sortify.aurora.domain.OrganizePlan
import com.sortify.aurora.domain.PlannedMove
import com.sortify.aurora.domain.RecordStatus
import com.sortify.aurora.domain.ScannedFile
import com.sortify.aurora.fs.FsEntry
import com.sortify.aurora.fs.StorageRef
import com.sortify.aurora.util.AppStrings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext

class BatchMoveJournal(
    private val batchDao: BatchDao,
    private val batchId: Long,
    private val action: OrganizeAction
) : MoveJournal {
    override suspend fun pending(source: FsEntry, destDir: String, destName: String): Long =
        batchDao.insertRecord(record(source, destDir, destName, RecordStatus.PENDING, null))

    override suspend fun setDest(recordId: Long, destPath: String) {
        batchDao.updateRecordDest(recordId, StorageRef.ofPath(destPath))
    }

    override suspend fun update(recordId: Long, status: RecordStatus, message: String?) {
        batchDao.updateRecord(recordId, status.name, message)
    }

    override suspend fun rejected(source: FsEntry, destDir: String, destName: String, message: String) {
        batchDao.insertRecord(record(source, destDir, destName, RecordStatus.FAILED, message))
    }

    private fun record(
        source: FsEntry,
        destDir: String,
        destName: String,
        status: RecordStatus,
        message: String?
    ) = MoveRecordEntity(
        batchId = batchId,
        action = action.name,
        status = status.name,
        sourceUri = StorageRef.ofPath(source.path),
        sourceName = source.name,
        sourceDir = source.path.substringBeforeLast('/'),
        sourceMime = "",
        sizeBytes = source.size,
        destUri = null,
        destDir = destDir,
        destName = destName,
        message = message,
        createdAt = System.currentTimeMillis()
    )
}

class PathBatchRunner(
    private val batchDao: BatchDao,
    private val gate: OperationGate,
    private val ops: PathFileOps = PathAccessOps
) {
    suspend fun run(
        locationId: Long,
        rootPath: String,
        plan: OrganizePlan,
        action: OrganizeAction,
        onProgress: (MoveProgress) -> Unit
    ): BatchResult {
        if (plan.moves.any { StorageRef.pathOf(it.source.uri) == null }) {
            return BatchResult(-1L, BatchState.FAILED, 0, 0, plan.moves.size, 0, AppStrings.get(R.string.eng_unexpected))
        }
        return gate.withLock {
            val job = currentCoroutineContext().job
            withContext(Dispatchers.IO) {
                val batchId = batchDao.insertBatch(
                    OrganizeBatchEntity(
                        locationId = locationId,
                        rootName = plan.rootName,
                        startedAt = System.currentTimeMillis(),
                        state = BatchState.RUNNING.name,
                        plannedCount = plan.moves.size
                    )
                )
                val journal = BatchMoveJournal(batchDao, batchId, action)
                val mover = PathMover(ops, journal)
                val nameCache = HashMap<String, MutableSet<String>>()
                val totals = Totals()
                try {
                    plan.moves.forEachIndexed { index, move ->
                        job.ensureActive()
                        onProgress(MoveProgress(index, plan.moves.size, move.source.name))
                        val outcome = moveOne(mover, journal, rootPath, move, action, nameCache)
                        totals.add(outcome.status, outcome.renamed)
                    }
                    finish(batchId, BatchState.COMPLETED)
                    totals.toResult(batchId, BatchState.COMPLETED)
                } catch (e: CancellationException) {
                    finish(batchId, BatchState.CANCELLED)
                    throw e
                } catch (e: Exception) {
                    finish(batchId, BatchState.FAILED)
                    totals.toResult(batchId, BatchState.FAILED, e.message ?: AppStrings.get(R.string.eng_unexpected))
                }
            }
        }
    }

    private suspend fun moveOne(
        mover: PathMover,
        journal: BatchMoveJournal,
        rootPath: String,
        move: PlannedMove,
        action: OrganizeAction,
        nameCache: MutableMap<String, MutableSet<String>>
    ): PathMover.Outcome {
        val source = toEntry(move.source)
        val externalDir = move.destTree?.let { StorageRef.pathOf(it) }
        if (move.destTree != null && externalDir == null) {
            val message = AppStrings.get(R.string.pm_external_unreadable)
            journal.rejected(source, move.destLabel.orEmpty(), move.destName, message)
            return PathMover.Outcome(RecordStatus.FAILED, false, message)
        }
        val destDir = when {
            externalDir != null -> externalDir
            move.destDir.isEmpty() -> rootPath
            else -> "$rootPath/${move.destDir}"
        }
        val taken = nameCache.getOrPut(destDir) { ops.listNames(destDir).toMutableSet() }
        return mover.move(source, destDir, move.destName, taken, copyOnly = action == OrganizeAction.COPY)
    }

    private fun toEntry(file: ScannedFile): FsEntry = FsEntry(
        path = StorageRef.pathOf(file.uri) ?: file.uri,
        name = file.name,
        size = file.size,
        isDirectory = false,
        lastModified = file.lastModified
    )

    private suspend fun finish(batchId: Long, state: BatchState) = withContext(NonCancellable) {
        batchDao.finishBatch(batchId, state.name, System.currentTimeMillis())
    }

    private class Totals {
        private var done = 0
        private var partial = 0
        private var failed = 0
        private var renamed = 0

        fun add(status: RecordStatus, renamedFile: Boolean) {
            when (status) {
                RecordStatus.DONE -> done++
                RecordStatus.PARTIAL -> partial++
                else -> failed++
            }
            if (renamedFile) renamed++
        }

        fun toResult(batchId: Long, state: BatchState, error: String? = null) =
            BatchResult(batchId, state, done, partial, failed, renamed, error)
    }
}
