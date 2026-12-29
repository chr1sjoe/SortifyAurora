package com.sortify.aurora.engine

import com.sortify.aurora.R
import com.sortify.aurora.data.MoveRecordEntity
import com.sortify.aurora.domain.OrganizeAction
import com.sortify.aurora.domain.RecordStatus
import com.sortify.aurora.fs.StorageRef
import com.sortify.aurora.util.AppStrings

class PathRecovery(
    private val ops: PathFileOps,
    private val mark: suspend (recordId: Long, status: RecordStatus, message: String) -> Unit
) {
    suspend fun resolvePending(record: MoveRecordEntity) {
        val label = record.destName ?: AppStrings.get(R.string.eng_word_file)
        val target = record.destUri?.let { StorageRef.pathOf(it) }
        if (target == null) {
            mark(record.id, RecordStatus.FAILED, AppStrings.get(R.string.eng_stop_check_label, label, record.destDir))
            return
        }
        val entry = ops.stat(target)
        if (entry == null) {
            mark(record.id, RecordStatus.FAILED, AppStrings.get(R.string.eng_stop_dest_missing))
            return
        }
        val incomplete = record.sizeBytes >= 0 && entry.size in 0L until record.sizeBytes
        if (!incomplete) {
            if (record.action == OrganizeAction.COPY.name) {
                mark(record.id, RecordStatus.DONE, AppStrings.get(R.string.eng_copy_done_before_close))
            } else {
                mark(record.id, RecordStatus.PARTIAL, AppStrings.get(R.string.eng_stop_after_copy))
            }
            return
        }
        val removed = ops.delete(target)
        val message = if (removed) {
            AppStrings.get(R.string.eng_stop_partial_removed)
        } else {
            AppStrings.get(R.string.eng_stop_partial_manual)
        }
        mark(record.id, RecordStatus.FAILED, message)
    }

    suspend fun resolveCopied(record: MoveRecordEntity) {
        if (record.action == OrganizeAction.COPY.name) {
            mark(record.id, RecordStatus.DONE, AppStrings.get(R.string.eng_copy_done_before_close))
            return
        }
        val source = StorageRef.pathOf(record.sourceUri)
        if (source == null) {
            mark(record.id, RecordStatus.PARTIAL, AppStrings.get(R.string.eng_check_both_manual))
            return
        }
        if (ops.stat(source) != null) {
            mark(record.id, RecordStatus.PARTIAL, AppStrings.get(R.string.eng_copy_done_source_kept))
        } else {
            mark(record.id, RecordStatus.DONE, AppStrings.get(R.string.eng_move_done_before_close))
        }
    }
}
