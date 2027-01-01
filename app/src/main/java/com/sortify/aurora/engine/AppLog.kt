package com.sortify.aurora.engine

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

object AppLog {
    private const val MEMORY = 2000
    private const val KEEP_FILES = 10
    private val FILE_NAME = Regex("sortify\\d{8}-\\d{6}\\.log")
    private val memory = ArrayDeque<String>()
    private val pending = ArrayDeque<String>()
    private val writer = Executors.newSingleThreadExecutor { Thread(it, "app-log").apply { isDaemon = true } }
    private var file: File? = null

    val path: String get() = synchronized(this) { file?.path.orEmpty() }

    fun start(dir: File, now: Date = Date()) {
        synchronized(this) {
            file = File(dir, "sortify" + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(now) + ".log")
        }
        writer.execute {
            runCatching {
                dir.listFiles { f -> f.isFile && FILE_NAME.matches(f.name) }.orEmpty()
                    .sortedByDescending { it.name }.drop(KEEP_FILES - 1).forEach { it.delete() }
            }
        }
    }

    fun info(message: String) = add("I", message.replace("\r", " ").replace("\n", " "))

    fun error(message: String, cause: Throwable? = null) {
        add("E", message.replace("\r", " ").replace("\n", " "))
        cause?.let { add("E", it.stackTraceToString().trimEnd()) }
    }

    fun result(action: String, ok: Boolean) = if (ok) info("$action: OK") else error("$action: FAILED")

    fun lines(): List<String> = synchronized(this) { memory.toList() }

    fun flush() = synchronized(this) {
        val target = file ?: return@synchronized
        if (pending.isEmpty()) return@synchronized
        runCatching {
            target.appendText(pending.joinToString("") { it + "\n" })
            pending.clear()
        }
        Unit
    }

    private fun add(level: String, text: String) {
        val line = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date()) + " $level $text"
        synchronized(this) {
            memory.addLast(line)
            pending.addLast(line)
            while (memory.size > MEMORY) memory.removeFirst()
            while (pending.size > MEMORY) pending.removeFirst()
        }
        writer.execute { flush() }
    }
}
