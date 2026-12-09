package com.example.data.curriculum

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Track A2 per-unit hide-AI switch (6 Dec 2026): pilot units with a real
 * human-authored text AND comprehension items that pass the repo's QA bars flip;
 * everything else keeps its text. Current pilot items are below the bar, so no
 * unit flips until the lifting pass lands (owner directive via Main, 6 Dec 2026).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class RealReadingReplacementStoreTest {

    private val store = RealReadingReplacementStore(ApplicationProvider.getApplicationContext<Context>())

    @Test
    fun pilotUnitsStayHiddenUntilItemsPassQaBar() {
        // 6 Dec 2026 (owner via Main): no flips until a stronger generation +
        // rubric review lifts the items. The word band was widened to
        // 600..1250 the same day (owner decision), so the pilot texts at
        // 889-932 words now pass it; the current pilot entries still fail the
        // item bars (option-length spread up to 4.7x, longest option correct
        // in 8 of 9 items), so the store's fail-closed gate must hold every
        // one back.
        for (unitId in listOf("s0-diagnose", "s4-challenge", "s4-ethics")) {
            assertNull("$unitId must stay on its labelled AI text until its items pass the QA bar",
                store.replacementFor(unitId))
        }
    }

    @Test
    fun nonPilotUnitKeepsItsText() {
        assertNull(store.replacementFor("s3-negotiate"))
        assertNull(store.replacementFor("no-such-unit"))
    }

    @Test
    fun replacementTextsContainNoAiMarkers() {
        // Corpus hygiene on the raw asset, independent of the QA gate: a real
        // human-authored passage must never carry the AI label.
        val context = ApplicationProvider.getApplicationContext<Context>()
        val root = org.json.JSONObject(
            context.assets.open("c1_real_readings_pilot.json").bufferedReader().use { it.readText() }
        )
        val units = root.getJSONArray("units")
        assertTrue(units.length() > 0)
        for (i in 0 until units.length()) {
            val text = units.getJSONObject(i).getJSONObject("passage").getString("text")
            assertTrue(!text.contains("KI-generiert"))
        }
    }
}
