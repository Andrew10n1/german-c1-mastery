package com.example.diagnostics

import android.content.Context
import android.content.pm.ApplicationInfo
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Local crash capture: writes uncaught exceptions to files in the app's private
 * dir so the user can export them (Profile → Diagnostics) or attach them to a
 * support mail. No network, no third-party SDK — consistent with the privacy
 * policy's no-trackers commitment.
 */
object CrashCapture {

    private const val DIR = "crash-reports"
    private const val MAX_REPORTS = 10
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { writeReport(appContext, thread, throwable) }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun writeReport(context: Context, thread: Thread, throwable: Throwable): File? {
        val dir = File(context.filesDir, DIR).apply { mkdirs() }
        val timestamp = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.US).format(Date())
        // Second-resolution timestamps collide when several reports land in the
        // same second; a sequence number keeps each file distinct.
        val existing = dir.listFiles()?.count { it.name.startsWith("crash-$timestamp") } ?: 0
        val isDebug = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val file = File(dir, "crash-$timestamp-${existing + 1}${if (isDebug) "-debug" else ""}.txt")
        return runCatching {
            file.writeText(
                buildString {
                    appendLine("time: $timestamp")
                    appendLine("thread: ${thread.name}")
                    appendLine("version: ${runCatching {
                        context.packageManager.getPackageInfo(context.packageName, 0).versionName
                    }.getOrNull() ?: "unknown"}")
                    appendLine(throwable.stackTraceToString())
                    throwable.cause?.let { appendLine("caused by:"); appendLine(it.stackTraceToString()) }
                }
            )
            trim(dir)
            file
        }.getOrNull()
    }

    fun reports(context: Context): List<File> =
        File(context.filesDir, DIR).listFiles()?.sortedByDescending { it.name } ?: emptyList()

    fun clear(context: Context) {
        File(context.filesDir, DIR).listFiles()?.forEach { it.delete() }
    }

    private fun trim(dir: File) {
        dir.listFiles()?.sortedByDescending { it.name }?.drop(MAX_REPORTS)?.forEach { it.delete() }
    }
}
