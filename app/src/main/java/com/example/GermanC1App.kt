package com.example

import android.app.Application
import android.os.StrictMode
import com.example.ai.GeminiApiKeyStore
import com.example.audio.StudioRetellAudio
import com.example.diagnostics.CrashCapture
import com.example.diagnostics.RemoteDiagnostics
import dagger.hilt.android.HiltAndroidApp
import kotlin.concurrent.thread

/** Application entry point for Hilt dependency injection (master spec §32). */
@HiltAndroidApp
class GermanC1App : Application() {
    override fun onCreate() {
        super.onCreate()
        // Force-stop/process death can bypass the exercise's usual disposal. These cache files
        // never carry over into a new process. Sweep before anyone opens a Studio recorder.
        StudioRetellAudio.discardOrphanedTakes(cacheDir)
        // Bug-scan fix E-P2-7 (29 Nov 2026): the key store used to be
        // initialised only in MainActivity.onCreate, so any background entry
        // point (worker, service, widget) touching Gemini first would throw.
        // initialize() is idempotent (plain assignment); the Activity call stays.
        GeminiApiKeyStore.initialize(this)
        // Feature switches (FeatureFlags.kt): load the stored on/off values before any screen reads them.
        FeatureFlags.init(this)
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().build()
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder().detectLeakedClosableObjects().detectLeakedSqlLiteObjects().penaltyLog().build()
            )
        }
        CrashCapture.install(this)
        com.example.diagnostics.ErrorLog.install(java.io.File(filesDir, "error-log"))
        // Optional remote diagnostics: no-op unless an endpoint is configured
        // (see RemoteDiagnosticsConfig). Background thread; never blocks start.
        thread(name = "remote-diagnostics") { runCatching { RemoteDiagnostics.uploadPending(this@GermanC1App) } }
    }
}
