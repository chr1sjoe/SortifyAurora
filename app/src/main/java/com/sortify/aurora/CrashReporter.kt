package com.sortify.aurora

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import android.util.Log

object CrashReporter {
    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            com.sortify.aurora.engine.AppLog.error("CRASH in ${thread.name}", error)
            com.sortify.aurora.engine.AppLog.flush()
            if (!java.io.File(com.sortify.aurora.engine.AppLog.path).isFile) runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, "sortify-aurora-crash-${System.currentTimeMillis()}.txt")
                    put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                }
                val resolver = context.contentResolver
                resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)?.let { uri ->
                    resolver.openOutputStream(uri)?.use { out ->
                        val report = "Android ${Build.VERSION.SDK_INT} ${Build.MODEL}\nThread ${thread.name}\n" +
                            Log.getStackTraceString(error)
                        out.write(report.toByteArray())
                    }
                }
            }
            previous?.uncaughtException(thread, error)
        }
    }
}
