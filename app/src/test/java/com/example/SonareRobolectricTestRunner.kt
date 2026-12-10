package com.example

import org.junit.runners.model.FrameworkMethod
import org.junit.runners.model.Statement
import com.example.SonareRobolectricTestRunner
import org.robolectric.shadows.ShadowLooper

/**
 * 10 Dec 2026 (Instinct): repo-wide Robolectric runner, replacing plain RobolectricTestRunner
 * everywhere. Two systematic guards against the fork-hang family that kept killing CI shards:
 *
 * 1. Fail-fast watchdog: any single test running longer than [HANG_LIMIT_SECONDS] prints every
 *    thread's stack (HANGDUMP lines, echoed into the Gradle log) and halts the JVM, so a stuck
 *    test fails the shard in ~2 minutes WITH its stack instead of silently burning the 15-minute
 *    job timeout. Previously this existed as per-class HangWatchdogRule; now it is everywhere.
 *
 * 2. Main-looper hygiene: after each test, the paused main looper is idled once so work a leaky
 *    test posted does not sit in the queue for the NEXT test in the fork (the "poisoned fork"
 *    mechanism behind setContent deadlocks and AppNotIdle victims that varied run to run).
 */
class SonareRobolectricTestRunner(testClass: Class<*>) : RobolectricTestRunner(testClass) {

    override fun methodBlock(method: FrameworkMethod): Statement {
        val base = super.methodBlock(method)
        return object : Statement() {
            override fun evaluate() {
                val done = java.util.concurrent.CountDownLatch(1)
                val watchdog = Thread {
                    if (!done.await(HANG_LIMIT_SECONDS, java.util.concurrent.TimeUnit.SECONDS)) {
                        val sb = StringBuilder()
                        sb.append("HANGDUMP test=${method.declaringClass.name}.${method.name} exceeded ${HANG_LIMIT_SECONDS}s\n")
                        for ((thread, stack) in Thread.getAllStackTraces()) {
                            sb.append("HANGDUMP thread \"${thread.name}\" state=${thread.state}\n")
                            stack.take(40).forEach { sb.append("HANGDUMP   at $it\n") }
                        }
                        System.err.print(sb)
                        System.err.flush()
                        Thread.sleep(3000)
                        Runtime.getRuntime().halt(3)
                    }
                }
                watchdog.isDaemon = true
                watchdog.name = "hang-watchdog"
                watchdog.start()
                try {
                    base.evaluate()
                } finally {
                    done.countDown()
                    try {
                        ShadowLooper.shadowMainLooper().idle()
                    } catch (_: Throwable) {
                        // Hygiene only; never fail a passing test on drain problems.
                    }
                }
            }
        }
    }

    private companion object {
        const val HANG_LIMIT_SECONDS = 120L
    }
}
