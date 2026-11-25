package com.example

import android.app.Application
import com.example.diagnostics.CrashCapture
import com.example.diagnostics.RemoteDiagnostics
import dagger.hilt.android.HiltAndroidApp
import kotlin.concurrent.thread

/** Application entry point for Hilt dependency injection (master spec §32). */
@HiltAndroidApp
class GermanC1App : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashCapture.install(this)
        // Optional remote diagnostics: no-op unless an endpoint is configured
        // (see RemoteDiagnosticsConfig). Background thread; never blocks start.
        thread(name = "remote-diagnostics") { runCatching { RemoteDiagnostics.uploadPending(this@GermanC1App) } }
    }
}
