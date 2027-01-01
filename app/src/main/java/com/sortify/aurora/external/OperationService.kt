package com.sortify.aurora.external

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.sortify.aurora.R
import com.sortify.aurora.util.AppLocale

class OperationService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.operation_running), NotificationManager.IMPORTANCE_LOW)
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_sortify)
            .setContentTitle(getString(R.string.operation_running))
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(ID, notification)
        }
        if (intent?.action == STOP) stopSelf()
        return START_NOT_STICKY
    }

    companion object {
        private const val CHANNEL = "file_operation"
        private const val ID = 4102
        private const val STOP = "stop"

        fun start(context: Context) {
            runCatching { context.startForegroundService(Intent(context, OperationService::class.java)) }
        }

        fun stop(context: Context) {
            runCatching { context.startService(Intent(context, OperationService::class.java).setAction(STOP)) }
        }
    }
}
