package com.sortify.aurora.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sortify.aurora.MainActivity
import com.sortify.aurora.R
import com.sortify.aurora.ui.Destination
import com.sortify.aurora.util.AppStrings

object Notifications {
    const val EXTRA_DESTINATION = "destination"
    const val ACTION_CANCEL = "com.sortify.aurora.action.CANCEL"
    const val EXTRA_KIND = "kind"
    const val KIND_ORGANIZE = "organize"
    const val KIND_CONVERT = "convert"

    private const val CHANNEL_SCAN = "scan"
    private const val CHANNEL_ORGANIZE = "organize"
    private const val CHANNEL_AUTOMATION = "automation"
    private const val CHANNEL_CONVERT = "convert"

    private const val ID_SCAN = 1001
    private const val ID_ORGANIZE = 1002
    private const val ID_AUTOMATION = 1003
    private const val ID_CONVERT = 1005

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_SCAN, AppStrings.get(R.string.notif_channel_scan), NotificationManager.IMPORTANCE_LOW),
                NotificationChannel(CHANNEL_ORGANIZE, AppStrings.get(R.string.notif_channel_organize), NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(CHANNEL_AUTOMATION, AppStrings.get(R.string.automation_row), NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(CHANNEL_CONVERT, AppStrings.get(R.string.notif_channel_convert), NotificationManager.IMPORTANCE_DEFAULT)
            )
        )
    }

    fun canNotify(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun scanStarted(context: Context, label: String) {
        post(context, ID_SCAN,
            base(context, CHANNEL_SCAN, AppStrings.get(R.string.notif_scanning, label), AppStrings.get(R.string.notif_scan_started), Destination.ANALYSIS)
                .setOngoing(true).setProgress(0, 0, true))
    }

    fun scanProgress(context: Context, label: String, filesFound: Int) {
        post(context, ID_SCAN,
            base(context, CHANNEL_SCAN, AppStrings.get(R.string.notif_scanning, label), AppStrings.get(R.string.notif_files_found, filesFound), Destination.ANALYSIS)
                .setOngoing(true).setProgress(0, 0, true))
    }

    fun scanCancelled(context: Context) {
        post(context, ID_SCAN,
            base(context, CHANNEL_SCAN, AppStrings.get(R.string.notif_scan_cancelled), AppStrings.get(R.string.notif_scan_cancelled_hint), null))
    }

    fun scanDone(context: Context, label: String, filesFound: Int) {
        post(context, ID_SCAN,
            base(context, CHANNEL_SCAN, AppStrings.get(R.string.notif_scan_done), AppStrings.get(R.string.notif_files_in, filesFound, label), Destination.ANALYSIS)
                .withAction(context, Destination.ORGANIZE, R.string.notif_action_organize))
    }

    fun organizeStarted(context: Context, count: Int) {
        post(context, ID_ORGANIZE,
            base(context, CHANNEL_ORGANIZE, AppStrings.get(R.string.notif_organizing), AppStrings.get(R.string.notif_processing, count), Destination.HISTORY)
                .setOngoing(true).setProgress(count, 0, false).withCancel(context, KIND_ORGANIZE, ID_ORGANIZE))
    }

    fun organizeProgress(context: Context, done: Int, total: Int) {
        post(context, ID_ORGANIZE,
            base(context, CHANNEL_ORGANIZE, AppStrings.get(R.string.notif_organizing), AppStrings.get(R.string.notif_progress_of, done, total), Destination.HISTORY)
                .setOngoing(true).setProgress(total, done, false).withCancel(context, KIND_ORGANIZE, ID_ORGANIZE))
    }

    fun organizeDone(context: Context, done: Int, failed: Int) {
        post(context, ID_ORGANIZE,
            base(context, CHANNEL_ORGANIZE, AppStrings.get(R.string.notif_organize_done),
                AppStrings.get(R.string.notif_organize_result, done, failed), Destination.HISTORY)
                .withAction(context, Destination.ORGANIZE, R.string.notif_action_organize))
    }

    fun organizeCancelled(context: Context) {
        post(context, ID_ORGANIZE,
            base(context, CHANNEL_ORGANIZE, AppStrings.get(R.string.notif_organize_cancelled), "", Destination.HISTORY))
    }

    fun conversionCancelled(context: Context) {
        post(context, ID_CONVERT,
            base(context, CHANNEL_CONVERT, AppStrings.get(R.string.notif_convert_cancelled), "", Destination.CONVERT))
    }

    fun automationPending(context: Context, label: String, count: Int) {
        post(context, ID_AUTOMATION,
            base(context, CHANNEL_AUTOMATION, AppStrings.get(R.string.notif_auto_pending, count),
                AppStrings.get(R.string.notif_auto_pending_hint, label), Destination.ORGANIZE)
                .withAction(context, Destination.AUTOMATION, R.string.notif_action_automation))
    }

    fun automationTriggered(context: Context, label: String, count: Int) {
        post(context, ID_AUTOMATION,
            base(context, CHANNEL_AUTOMATION, AppStrings.get(R.string.notif_auto_active),
                AppStrings.get(R.string.notif_auto_organizing, count, label), Destination.HISTORY))
    }

    fun automationDone(context: Context, label: String, done: Int, failed: Int) {
        post(context, ID_AUTOMATION,
            base(context, CHANNEL_AUTOMATION, AppStrings.get(R.string.notif_auto_done),
                AppStrings.get(R.string.notif_auto_result, done, label, failed), Destination.HISTORY)
                .withAction(context, Destination.AUTOMATION, R.string.notif_action_automation))
    }

    fun conversionStarted(context: Context, name: String) {
        post(context, ID_CONVERT,
            base(context, CHANNEL_CONVERT, AppStrings.get(R.string.notif_convert_started), name, Destination.CONVERT).setOngoing(true).setProgress(0, 0, true).withCancel(context, KIND_CONVERT, ID_CONVERT))
    }

    fun conversionDone(context: Context, name: String, savedName: String) {
        post(context, ID_CONVERT,
            base(context, CHANNEL_CONVERT, AppStrings.get(R.string.notif_convert_done), AppStrings.get(R.string.notif_convert_pair, name, savedName), Destination.CONVERT))
    }

    fun conversionFailed(context: Context, name: String, message: String) {
        post(context, ID_CONVERT,
            base(context, CHANNEL_CONVERT, AppStrings.get(R.string.notif_convert_failed), AppStrings.get(R.string.notif_convert_failed_detail, name, message), Destination.CONVERT))
    }

    private fun NotificationCompat.Builder.withCancel(
        context: Context,
        kind: String,
        requestCode: Int
    ): NotificationCompat.Builder {
        val intent = Intent(context, CancelReceiver::class.java).apply {
            action = ACTION_CANCEL
            putExtra(EXTRA_KIND, kind)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return addAction(0, AppStrings.get(R.string.notif_action_cancel), pending)
    }

    private fun NotificationCompat.Builder.withAction(
        context: Context,
        destination: Destination,
        titleRes: Int
    ): NotificationCompat.Builder = addAction(0, AppStrings.get(titleRes), openIntent(context, destination))

    private fun base(
        context: Context,
        channel: String,
        title: String,
        text: String,
        destination: Destination?
    ): NotificationCompat.Builder =
        NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_sortify)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openIntent(context, destination))
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)

    private fun openIntent(context: Context, destination: Destination?): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (destination != null) putExtra(EXTRA_DESTINATION, destination.name)
        }
        return PendingIntent.getActivity(
            context,
            destination?.ordinal ?: 0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    @SuppressLint("MissingPermission")
    private fun post(context: Context, id: Int, builder: NotificationCompat.Builder) {
        if (!canNotify(context)) return
        NotificationManagerCompat.from(context).notify(id, builder.build())
    }
}
