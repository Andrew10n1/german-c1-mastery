package com.example

import android.app.Application
import android.os.StrictMode
import com.example.diagnostics.CrashCapture
import com.example.diagnostics.RemoteDiagnostics
import dagger.hilt.android.HiltAndroidApp
import kotlin.concurrent.thread

/** Application entry point for Hilt dependency injection (master spec §32). */
@HiltAndroidApp
class GermanC1App : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().build()
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder().detectLeakedClosableObjects().detectLeakedSqlLiteObjects().penaltyLog().build()
            )
        }
        CrashCapture.install(this)
        // Optional remote diagnostics: no-op unless an endpoint is configured
        // (see RemoteDiagnosticsConfig). Background thread; never blocks start.
        thread(name = "remote-diagnostics") { runCatching { RemoteDiagnostics.uploadPending(this@GermanC1App) } }
    }
}
