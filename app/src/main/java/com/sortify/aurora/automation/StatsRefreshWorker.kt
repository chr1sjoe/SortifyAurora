package com.sortify.aurora.automation

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ListenableWorker.Result
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sortify.aurora.SortifyApp
import com.sortify.aurora.data.LocationStats
import com.sortify.aurora.domain.categoryStats
import com.sortify.aurora.engine.ScanOptionsStore
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit
import com.sortify.aurora.fs.StorageRef
import com.sortify.aurora.fs.PathAccess
import com.sortify.aurora.engine.PathScanner
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.ExistingWorkPolicy

class StatsRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as SortifyApp
        val locations = app.database.locationDao().observeAll().first()
        for (location in locations) {
            val pathRoot = StorageRef.pathOf(location.treeUri) ?: continue
            runCatching {
                val result = PathScanner(list = { PathAccess.list(it) }, readHead = { PathAccess.readHead(it) })
                    .scan(pathRoot, app.indexStore.load(location.id), ScanOptionsStore.load(app, location.id)) { }
                app.indexStore.save(location.id, result.files)
                app.statsCache.save(
                    location.id,
                    LocationStats(
                        scannedAt = result.scannedAt,
                        fileCount = result.files.size,
                        folderCount = result.folderCount,
                        totalBytes = result.totalBytes,
                        categories = result.files.categoryStats()
                    )
                )
            }
        }
        return Result.success()
    }
}

object StatsRefreshScheduler {
    private const val WORK_NAME = "sortify-stats-refresh"
    private const val NOW_NAME = "sortify-stats-now"

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<StatsRefreshWorker>(2, TimeUnit.HOURS).build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun runNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<StatsRefreshWorker>().build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(NOW_NAME, ExistingWorkPolicy.KEEP, request)
    }
}
