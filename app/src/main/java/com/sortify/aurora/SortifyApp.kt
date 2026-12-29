package com.sortify.aurora

import android.content.Context
import android.app.Application
import com.sortify.aurora.automation.AutomationStore
import com.sortify.aurora.data.AppDatabase
import com.sortify.aurora.data.IndexStore
import com.sortify.aurora.data.StatsCache
import com.sortify.aurora.engine.OperationGate
import com.sortify.aurora.engine.RecoveryManager
import com.sortify.aurora.notify.Notifications
import com.sortify.aurora.util.PerformanceStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.sortify.aurora.util.AppStrings
import com.sortify.aurora.automation.StatsRefreshScheduler
import com.sortify.aurora.automation.WatchFolderScheduler
import com.sortify.aurora.automation.DefaultLocations
import com.sortify.aurora.automation.AutomationScheduler

class SortifyApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val gate = OperationGate()

    val database: AppDatabase by lazy { AppDatabase.create(this) }
    val recovery: RecoveryManager by lazy { RecoveryManager(database.batchDao(), gate) }
    val indexStore: IndexStore by lazy { IndexStore(this) }
    val statsCache: StatsCache by lazy { StatsCache(this) }
    val automationStore: AutomationStore by lazy { AutomationStore(this) }
    val performance: PerformanceStore by lazy { PerformanceStore(this) }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        CrashReporter.install(this)
    }

    override fun onCreate() {
        super.onCreate()
        AppStrings.init(this)
        Notifications.createChannels(this)
        StatsRefreshScheduler.schedule(this)
        appScope.launch {
            DefaultLocations.seedIfNeeded(this@SortifyApp)
            StatsRefreshScheduler.runNow(this@SortifyApp)
        }
        WatchFolderScheduler.schedule(this)
        AutomationScheduler.apply(this, automationStore.settings())
        appScope.launch {
            runCatching { recovery.recover() }
        }
    }
}
