package com.sortify.aurora.automation

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.sortify.aurora.util.PerformanceStore
import java.util.concurrent.TimeUnit

object AutomationScheduler {
    private const val WORK_NAME = "sortify-automation"

    fun apply(context: Context, settings: AutomationSettings) {
        val work = WorkManager.getInstance(context)
        if (!settings.enabled) {
            work.cancelUniqueWork(WORK_NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<AutomationWorker>(
            maxOf(settings.intervalHours, PerformanceStore(context).minAutomationHours()).toLong(),
            TimeUnit.HOURS
        ).build()
        work.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}
