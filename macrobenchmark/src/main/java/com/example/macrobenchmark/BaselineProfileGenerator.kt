package com.example.macrobenchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test

/**
 * Generates the app's baseline profile (12 Dec 2026, speed pass). Run only by the perf-probe workflow on an
 * API 33+ emulator; the output is reviewed and copied to app/src/main/baseline-prof.txt by hand. The journey is
 * the one a learner does every day: cold start, past the welcome screens, then each dock tab with a scroll.
 */
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    private val targetPackage = "com.aistudio.germanc1.vxmqpl.bench"

    @Test
    fun generate() = rule.collect(
        packageName = targetPackage,
        maxIterations = 3,
        stableIterations = 2,
        includeInStartupProfile = true
    ) {
        pressHome()
        startActivityAndWait()
        val onboarding = listOf("Sonare öffnen", "Später", "Beginnen", "Weiter", "Überspringen", "Fertig", "Los")
        for (step in 0 until 16) {
            if (device.hasObject(By.text("Heute")) && device.hasObject(By.text("Studio"))) break
            val next = onboarding.firstNotNullOfOrNull { device.findObject(By.text(it)) }
            next?.click()
            device.waitForIdle()
            Thread.sleep(1_500)
        }
        for (tab in listOf("Heute", "Studio", "Entdecken", "Bibliothek")) {
            device.wait(Until.hasObject(By.text(tab)), 5_000)
            device.findObject(By.text(tab))?.click() ?: continue
            device.waitForIdle()
            Thread.sleep(1_500)
            val scrollable = device.findObject(By.scrollable(true))
            if (scrollable != null) {
                scrollable.setGestureMargin(device.displayWidth / 5)
                scrollable.fling(Direction.DOWN)
                device.waitForIdle()
                scrollable.fling(Direction.UP)
                device.waitForIdle()
            }
        }
    }
}
