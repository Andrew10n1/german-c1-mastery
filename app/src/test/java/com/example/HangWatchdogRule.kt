package com.example

import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

/**
 * 3 Dec 2026 (Instinct): fail-fast hang diagnosis. If a test runs longer than
 * [limitSeconds], print every thread's stack (lines prefixed HANGDUMP, echoed into the
 * Gradle log by app/build.gradle.kts) and halt the test JVM, so a stuck Robolectric/Compose
 * test fails the shard in ~2 minutes with its stack instead of silently burning the job.
 * Normal tests in the classes that use it finish in seconds.
 */
class HangWatchdogRule(private val limitSeconds: Long = 120) : TestRule {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            val done = java.util.concurrent.CountDownLatch(1)
            val watchdog = Thread {
                if (!done.await(limitSeconds, java.util.concurrent.TimeUnit.SECONDS)) {
                    val sb = StringBuilder()
                    sb.append("HANGDUMP test=${description.className}.${description.methodName} exceeded ${limitSeconds}s\n")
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
            }
        }
    }
}
