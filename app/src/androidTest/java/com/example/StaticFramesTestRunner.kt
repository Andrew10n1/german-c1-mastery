package com.example

import android.os.Bundle
import androidx.test.runner.AndroidJUnitRunner
import com.example.ui.theme.staticFramesRequestedByTestRunner

/**
 * Instrumented-test runner (15 Dec 2026): requests static animation frames before the
 * target application is created, so device tests idle deterministically and teardown
 * disposal cannot race an in-flight frame. Lives in the test APK only; the release app
 * never sets the flag.
 */
class StaticFramesTestRunner : AndroidJUnitRunner() {
    override fun onCreate(arguments: Bundle) {
        staticFramesRequestedByTestRunner = true
        super.onCreate(arguments)
    }
}
