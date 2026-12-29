package com.sortify.aurora.engine

import com.sortify.aurora.domain.RecordStatus
import com.sortify.aurora.fs.FsEntry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeOps : PathFileOps {
    val files = HashMap<String, FsEntry>()
    var failCopy = false
    var truncateCopy = false
    var failDelete = false

    override fun stat(path: String): FsEntry? = files[path]

    override fun mkdirs(path: String): Boolean = true

    override fun copy(src: String, dst: String): Boolean {
        if (failCopy) return false
        val source = files[src] ?: return false
        if (files.containsKey(dst)) return false
        val size = if (truncateCopy) source.size - 1 else source.size
        files[dst] = source.copy(path = dst, name = dst.substringAfterLast('/'), size = size)
        return true
    }

    override fun delete(path: String): Boolean {
        if (failDelete) return false
        return files.remove(path) != null
    }

    override fun listNames(dir: String): Set<String> =
        files.keys.filter { it.substringBeforeLast('/') == dir }.map { it.substringAfterLast('/').lowercase() }.toSet()
}

private class FakeJournal : MoveJournal {
    val status = HashMap<Long, RecordStatus>()
    val rejectedNames = ArrayList<String>()
    private var nextId = 1L

    override suspend fun pending(source: FsEntry, destDir: String, destName: String): Long {
        val id = nextId++
        status[id] = RecordStatus.PENDING
        return id
    }

    override suspend fun setDest(recordId: Long, destPath: String) {}

    override suspend fun update(recordId: Long, status: RecordStatus, message: String?) {
        this.status[recordId] = status
    }

    override suspend fun rejected(source: FsEntry, destDir: String, destName: String, message: String) {
        rejectedNames.add(source.name)
    }
}

class PathMoverTest {
    private val download = "/storage/emulated/0/Download"
    private val documents = "/storage/emulated/0/Documents"
    private val source = FsEntry("$download/a.pdf", "a.pdf", 10L, false, 1000L)

    private fun setup(): Pair<FakeOps, FakeJournal> {
        val ops = FakeOps()
        ops.files[source.path] = source
        return ops to FakeJournal()
    }

    @Test
    fun moveCopiesVerifiesAndRemovesSource() = runBlocking {
        val (ops, journal) = setup()
        val out = PathMover(ops, journal).move(source, documents, "a.pdf", mutableSetOf(), copyOnly = false)
        assertEquals(RecordStatus.DONE, out.status)
        assertFalse(ops.files.containsKey(source.path))
        assertEquals(10L, ops.files["$documents/a.pdf"]?.size)
    }

    @Test
    fun copyOnlyKeepsSource() = runBlocking {
        val (ops, journal) = setup()
        val out = PathMover(ops, journal).move(source, documents, "a.pdf", mutableSetOf(), copyOnly = true)
        assertEquals(RecordStatus.DONE, out.status)
        assertTrue(ops.files.containsKey(source.path))
        assertTrue(ops.files.containsKey("$documents/a.pdf"))
    }

    @Test
    fun changedSourceIsRejectedBeforeAnyWrite() = runBlocking {
        val (ops, journal) = setup()
        ops.files[source.path] = source.copy(size = 99L)
        val out = PathMover(ops, journal).move(source, documents, "a.pdf", mutableSetOf(), copyOnly = false)
        assertEquals(RecordStatus.FAILED, out.status)
        assertFalse(ops.files.containsKey("$documents/a.pdf"))
        assertEquals(listOf("a.pdf"), journal.rejectedNames)
    }

    @Test
    fun nameConflictIsRenamedAndExistingFileIsKept() = runBlocking {
        val (ops, journal) = setup()
        ops.files["$documents/a.pdf"] = FsEntry("$documents/a.pdf", "a.pdf", 3L, false, 1L)
        val out = PathMover(ops, journal).move(source, documents, "a.pdf", mutableSetOf("a.pdf"), copyOnly = false)
        assertEquals(RecordStatus.DONE, out.status)
        assertTrue(out.renamed)
        assertEquals(3L, ops.files["$documents/a.pdf"]?.size)
    }

    @Test
    fun sizeMismatchRemovesCopyAndKeepsSource() = runBlocking {
        val (ops, journal) = setup()
        ops.truncateCopy = true
        val out = PathMover(ops, journal).move(source, documents, "a.pdf", mutableSetOf(), copyOnly = false)
        assertEquals(RecordStatus.FAILED, out.status)
        assertNull(ops.files["$documents/a.pdf"])
        assertTrue(ops.files.containsKey(source.path))
    }

    @Test
    fun failedSourceDeleteLeavesPartialStatus() = runBlocking {
        val (ops, journal) = setup()
        ops.failDelete = true
        val out = PathMover(ops, journal).move(source, documents, "a.pdf", mutableSetOf(), copyOnly = false)
        assertEquals(RecordStatus.PARTIAL, out.status)
        assertTrue(ops.files.containsKey("$documents/a.pdf"))
    }

    @Test
    fun restoreReturnsFileAndRemovesCopy() = runBlocking {
        val (ops, journal) = setup()
        val mover = PathMover(ops, journal)
        mover.move(source, documents, "a.pdf", mutableSetOf(), copyOnly = false)
        val out = mover.restore("$documents/a.pdf", 10L, download, "a.pdf", mutableSetOf())
        assertEquals(RecordStatus.UNDONE, out.status)
        assertEquals(10L, ops.files["$download/a.pdf"]?.size)
        assertFalse(ops.files.containsKey("$documents/a.pdf"))
    }
}
