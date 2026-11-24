package com.example

import android.app.Application
import com.example.diagnostics.CrashCapture
import dagger.hilt.android.HiltAndroidApp

/** Application entry point for Hilt dependency injection (master spec §32). */
@HiltAndroidApp
class GermanC1App : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashCapture.install(this)
    }
}
