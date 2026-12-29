package com.sortify.aurora.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CancelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Notifications.ACTION_CANCEL) return
        when (intent.getStringExtra(Notifications.EXTRA_KIND)) {
            Notifications.KIND_ORGANIZE -> {
                BackgroundJobs.cancelOrganize()
                Notifications.organizeCancelled(context)
            }
            Notifications.KIND_CONVERT -> {
                BackgroundJobs.cancelConvert()
                Notifications.conversionCancelled(context)
            }
        }
    }
}
