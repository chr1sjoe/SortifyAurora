package com.sortify.aurora.engine

import com.sortify.aurora.R
import com.sortify.aurora.domain.OrganizePlanner
import com.sortify.aurora.domain.RecordStatus
import com.sortify.aurora.fs.FsEntry
import com.sortify.aurora.util.AppStrings

interface PathFileOps {
    fun stat(path: String): FsEntry?
    fun mkdirs(path: String): Boolean
    fun copy(src: String, dst: String): Boolean
    fun delete(path: String): Boolean
    fun listNames(dir: String): Set<String>
    fun deleteEmptyDir(path: String): Boolean = false
}

interface MoveJournal {
    suspend fun pending(source: FsEntry, destDir: String, destName: String): Long
    suspend fun setDest(recordId: Long, destPath: String)
    suspend fun update(recordId: Long, status: RecordStatus, message: String?)
    suspend fun rejected(source: FsEntry, destDir: String, destName: String, message: String)
}

class PathMover(private val ops: PathFileOps, private val journal: MoveJournal) {
    data class Outcome(val status: RecordStatus, val renamed: Boolean, val message: String? = null)

    suspend fun move(
        source: FsEntry,
        destDir: String,
        desiredName: String,
        takenNames: MutableSet<String>,
        copyOnly: Boolean
    ): Outcome {
        val current = ops.stat(source.path)
        if (current == null || !sameAs(current, source)) {
            val message = AppStrings.get(R.string.pm_changed)
            journal.rejected(source, destDir, desiredName, message)
            return Outcome(RecordStatus.FAILED, false, message)
        }
        if (!ops.mkdirs(destDir)) {
            val message = AppStrings.get(R.string.pm_dest_failed)
            journal.rejected(source, destDir, desiredName, message)
            return Outcome(RecordStatus.FAILED, false, message)
        }
        val name = OrganizePlanner.uniqueName(desiredName, takenNames)
        val renamed = name != desiredName
        val target = "$destDir/$name"
        if (ops.stat(target) != null) {
            val message = AppStrings.get(R.string.pm_name_taken)
            journal.rejected(source, destDir, name, message)
            return Outcome(RecordStatus.FAILED, renamed, message)
        }
        takenNames.add(name.lowercase())
        val recordId = journal.pending(source, destDir, name)
        journal.setDest(recordId, target)
        if (!ops.copy(source.path, target)) {
            val message = AppStrings.get(R.string.pm_copy_failed)
            journal.update(recordId, RecordStatus.FAILED, message)
            return Outcome(RecordStatus.FAILED, renamed, message)
        }
        val written = ops.stat(target)
        if (written == null || (source.size >= 0 && written.size != source.size)) {
            ops.delete(target)
            val message = AppStrings.get(R.string.pm_size_mismatch)
            journal.update(recordId, RecordStatus.FAILED, message)
            return Outcome(RecordStatus.FAILED, renamed, message)
        }
        journal.update(recordId, RecordStatus.COPIED, null)
        if (copyOnly) {
            journal.update(recordId, RecordStatus.DONE, null)
            return Outcome(RecordStatus.DONE, renamed)
        }
        return removeSource(recordId, source, renamed)
    }

    suspend fun restore(
        copiedPath: String,
        expectedSize: Long,
        originalDir: String,
        originalName: String,
        takenNames: MutableSet<String>
    ): Outcome {
        val copy = ops.stat(copiedPath)
            ?: return Outcome(RecordStatus.FAILED, false, AppStrings.get(R.string.pm_missing_copy))
        if (expectedSize >= 0 && copy.size != expectedSize) {
            return Outcome(RecordStatus.FAILED, false, AppStrings.get(R.string.pm_changed))
        }
        if (!ops.mkdirs(originalDir)) {
            return Outcome(RecordStatus.FAILED, false, AppStrings.get(R.string.pm_dest_failed))
        }
        val name = OrganizePlanner.uniqueName(originalName, takenNames)
        val renamed = name != originalName
        val target = "$originalDir/$name"
        if (ops.stat(target) != null) {
            return Outcome(RecordStatus.FAILED, renamed, AppStrings.get(R.string.pm_name_taken))
        }
        takenNames.add(name.lowercase())
        if (!ops.copy(copiedPath, target)) {
            return Outcome(RecordStatus.FAILED, renamed, AppStrings.get(R.string.pm_copy_failed))
        }
        val restored = ops.stat(target)
        if (restored == null || (expectedSize >= 0 && restored.size != expectedSize)) {
            ops.delete(target)
            return Outcome(RecordStatus.FAILED, renamed, AppStrings.get(R.string.pm_size_mismatch))
        }
        if (ops.delete(copiedPath)) return Outcome(RecordStatus.UNDONE, renamed)
        return Outcome(RecordStatus.PARTIAL, renamed, AppStrings.get(R.string.pm_source_locked))
    }

    private suspend fun removeSource(recordId: Long, source: FsEntry, renamed: Boolean): Outcome {
        val now = ops.stat(source.path)
        if (now == null) {
            val message = AppStrings.get(R.string.pm_source_gone)
            journal.update(recordId, RecordStatus.DONE, message)
            return Outcome(RecordStatus.DONE, renamed, message)
        }
        if (!sameAs(now, source)) {
            val message = AppStrings.get(R.string.pm_source_changed)
            journal.update(recordId, RecordStatus.PARTIAL, message)
            return Outcome(RecordStatus.PARTIAL, renamed, message)
        }
        if (ops.delete(source.path)) {
            journal.update(recordId, RecordStatus.DONE, null)
            return Outcome(RecordStatus.DONE, renamed)
        }
        val message = AppStrings.get(R.string.pm_source_locked)
        journal.update(recordId, RecordStatus.PARTIAL, message)
        return Outcome(RecordStatus.PARTIAL, renamed, message)
    }

    private fun sameAs(current: FsEntry, source: FsEntry): Boolean =
        current.name == source.name &&
            (source.size < 0 || current.size == source.size) &&
            (source.lastModified <= 0 || current.lastModified == source.lastModified)
}
