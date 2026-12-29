package com.sortify.aurora.engine

import com.sortify.aurora.data.MoveRecordEntity
import com.sortify.aurora.domain.OrganizeAction
import com.sortify.aurora.domain.RecordStatus
import com.sortify.aurora.fs.FsEntry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class RecoveryOps : PathFileOps {
    val files = HashMap<String, FsEntry>()

    override fun stat(path: String): FsEntry? = files[path]
    override fun mkdirs(path: String): Boolean = true
    override fun copy(src: String, dst: String): Boolean = false
    override fun delete(path: String): Boolean = files.remove(path) != null
    override fun listNames(dir: String): Set<String> = emptySet()
}

class PathRecoveryTest {

    private val source = "/storage/emulated/0/Download/a.pdf"
    private val dest = "/storage/emulated/0/Documents/a.pdf"

    private fun record(
        id: Long,
        action: OrganizeAction,
        destUri: String?,
        size: Long = 10L
    ) = MoveRecordEntity(
        id = id,
        batchId = 1L,
        action = action.name,
        status = RecordStatus.PENDING.name,
        sourceUri = "path:$source",
        sourceName = "a.pdf",
        sourceDir = "/storage/emulated/0/Download",
        sourceMime = "",
        sizeBytes = size,
        destUri = destUri,
        destDir = "/storage/emulated/0/Documents",
        destName = "a.pdf",
        message = null,
        createdAt = 0L
    )

    private fun harness(ops: RecoveryOps): Pair<PathRecovery, MutableMap<Long, RecordStatus>> {
        val marks = HashMap<Long, RecordStatus>()
        val recovery = PathRecovery(ops) { id, status, _ -> marks[id] = status }
        return recovery to marks
    }

    @Test
    fun incompleteCopyIsRemovedAndMarkedFailed() = runBlocking {
        val ops = RecoveryOps()
        ops.files[dest] = FsEntry(dest, "a.pdf", 3L, false)
        val (recovery, marks) = harness(ops)
        recovery.resolvePending(record(1L, OrganizeAction.MOVE, "path:$dest"))
        assertEquals(RecordStatus.FAILED, marks[1L])
        assertFalse(ops.files.containsKey(dest))
    }

    @Test
    fun pendingWithoutRecordedDestinationKeepsEverything() = runBlocking {
        val ops = RecoveryOps()
        ops.files[source] = FsEntry(source, "a.pdf", 10L, false)
        val (recovery, marks) = harness(ops)
        recovery.resolvePending(record(2L, OrganizeAction.MOVE, null))
        assertEquals(RecordStatus.FAILED, marks[2L])
        assertTrue(ops.files.containsKey(source))
    }

    @Test
    fun completeMoveCopyIsMarkedPartialAndSourceKept() = runBlocking {
        val ops = RecoveryOps()
        ops.files[source] = FsEntry(source, "a.pdf", 10L, false)
        ops.files[dest] = FsEntry(dest, "a.pdf", 10L, false)
        val (recovery, marks) = harness(ops)
        recovery.resolvePending(record(3L, OrganizeAction.MOVE, "path:$dest"))
        assertEquals(RecordStatus.PARTIAL, marks[3L])
        assertTrue(ops.files.containsKey(dest))
        assertTrue(ops.files.containsKey(source))
    }

    @Test
    fun completeCopyIsMarkedDone() = runBlocking {
        val ops = RecoveryOps()
        ops.files[dest] = FsEntry(dest, "a.pdf", 10L, false)
        val (recovery, marks) = harness(ops)
        recovery.resolvePending(record(4L, OrganizeAction.COPY, "path:$dest"))
        assertEquals(RecordStatus.DONE, marks[4L])
    }

    @Test
    fun missingDestinationIsMarkedFailedWithoutDeleting() = runBlocking {
        val ops = RecoveryOps()
        ops.files[source] = FsEntry(source, "a.pdf", 10L, false)
        val (recovery, marks) = harness(ops)
        recovery.resolvePending(record(5L, OrganizeAction.MOVE, "path:$dest"))
        assertEquals(RecordStatus.FAILED, marks[5L])
        assertTrue(ops.files.containsKey(source))
    }

    @Test
    fun copiedMoveWithSourceGoneIsDone() = runBlocking {
        val ops = RecoveryOps()
        val (recovery, marks) = harness(ops)
        recovery.resolveCopied(record(6L, OrganizeAction.MOVE, "path:$dest"))
        assertEquals(RecordStatus.DONE, marks[6L])
    }

    @Test
    fun copiedMoveWithSourceStillThereIsPartial() = runBlocking {
        val ops = RecoveryOps()
        ops.files[source] = FsEntry(source, "a.pdf", 10L, false)
        val (recovery, marks) = harness(ops)
        recovery.resolveCopied(record(7L, OrganizeAction.MOVE, "path:$dest"))
        assertEquals(RecordStatus.PARTIAL, marks[7L])
    }
}
