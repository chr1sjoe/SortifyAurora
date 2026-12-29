package com.sortify.aurora.automation

import android.content.Context
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ListenableWorker.Result
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sortify.aurora.SortifyApp
import com.sortify.aurora.convert.ConvertOptions
import com.sortify.aurora.convert.ConverterRunner
import com.sortify.aurora.data.WatchFolderStore
import com.sortify.aurora.fs.PathAccess
import java.io.File
import java.util.concurrent.TimeUnit

class WatchFolderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as SortifyApp
        if (!PathAccess.hasDirectAccess()) return Result.success()
        val runner = ConverterRunner(app)
        val started = System.currentTimeMillis()
        for (watch in WatchFolderStore.load(app)) {
            if (!watch.inputUri.startsWith("/")) continue
            val done = WatchFolderStore.processed(app, watch.id)
            val files = runCatching { PathAccess.list(watch.inputUri).orEmpty() }
                .getOrDefault(emptyList())
                .filter { !it.isDirectory }
            val now = System.currentTimeMillis()
            var handled = 0
            for (file in files) {
                if (handled >= MAX_PER_RUN || System.currentTimeMillis() - started > TIME_BUDGET_MS) break
                if (file.path in done || isUnfinished(file.name) || now - file.lastModified < SETTLE_MS) continue
                handled++
                runCatching {
                    runner.run(
                        Uri.fromFile(File(file.path)),
                        file.name,
                        watch.target,
                        watch.quality,
                        File(watch.outputUri),
                        ConvertOptions(watch.maxSide, watch.square)
                    )
                }
                WatchFolderStore.markProcessed(app, watch.id, file.path)
            }
        }
        return Result.success()
    }

    private fun isUnfinished(name: String): Boolean =
        name.substringAfterLast('.', "").lowercase() in UNFINISHED

    companion object {
        private const val MAX_PER_RUN = 100
        private const val TIME_BUDGET_MS = 8 * 60_000L
        private const val SETTLE_MS = 2 * 60_000L
        private val UNFINISHED = setOf("crdownload", "part", "tmp", "download", "partial")
    }
}

object WatchFolderScheduler {
    private const val WORK_NAME = "sortify-watch-folders"

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<WatchFolderWorker>(1, TimeUnit.HOURS).build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }
}
