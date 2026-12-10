package com.example

import org.junit.runners.model.FrameworkMethod
import org.junit.runners.model.Statement
import org.robolectric.RobolectricTestRunner

/**
 * 10 Dec 2026 (Instinct): repo-wide Robolectric runner, replacing plain RobolectricTestRunner
 * everywhere. Two systematic guards against the fork-hang family that kept killing CI shards:
 *
 * 1. Fail-fast watchdog: any single test running longer than [HANG_LIMIT_SECONDS] prints every
 *    thread's stack (HANGDUMP lines, echoed into the Gradle log) and halts the JVM, so a stuck
 *    test fails the shard in ~2 minutes WITH its stack instead of silently burning the 15-minute
 *    job timeout. Previously this existed as per-class HangWatchdogRule; now it is everywhere.
 *
 * 2. NO post-test main-looper drain (removed after two CI failures, 10 Dec 2026): idling the
 *    paused looper from the worker thread AFTER Robolectric's main-thread section has closed
 *    pokes TestLooperManagerCompat outside its controlled flow; intermittently it leaves the
 *    queue in legacy-acquired state, so the NEXT test's runOnMainThread posts into a queue
 *    nobody polls (worker parked in FutureTask.get, main thread parked in getTask - run
 *    48529556705 shard 3) or makes the dialog attach invisible to waitForIdle (deterministic
 *    HeuteCoverSemanticsTest sheet failure, runs 48524702484/48526217827). Leak sources are
 *    fixed at the source instead (guardedAnimateFloat + renderAnimationsStatic gates), and
 *    Robolectric resets scheduler state between methods, so there is nothing left to drain.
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
                // Per-test hygiene (10 Dec 2026, Instinct; per the AI-Studio second opinion Main
                // relayed): under fork reuse (maxTestForks=2, many classes per JVM) a test-only
                // global left dirty poisons the NEXT class in the same fork, and the failure is
                // misattributed. Log the leak (POISONLEAK lines land in the shard log, so the
                // polluter class is findable) AND reset, so the leak cannot poison onward. The
                // compose clock is per-rule and recreated for each test, so there is nothing to
                // reset there; the test-only animation flag is the one global that survives.
                if (com.example.ui.theme.forceAnimationsUnderRobolectric) {
                    System.err.println(
                        "POISONLEAK " + method.declaringClass.name + "." + method.name +
                        ": forceAnimationsUnderRobolectric was still true at test start (leaked by a previous test in this fork); resetting"
                    )
                    System.err.flush()
                    com.example.ui.theme.forceAnimationsUnderRobolectric = false
                }
                try {
                    base.evaluate()
                } finally {
                    done.countDown()
                }
            }
        }
    }

    private companion object {
        const val HANG_LIMIT_SECONDS = 120L
    }
}
