package com.example.data.curriculum

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Track A2 per-unit hide-AI switch (6 Dec 2026): pilot units with a real
 * human-authored text AND comprehension items flip; everything else keeps its text.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class RealReadingReplacementStoreTest {

    private val store = RealReadingReplacementStore(ApplicationProvider.getApplicationContext<Context>())

    @Test
    fun pilotUnitsFlipToRealTextWithItems() {
        for (unitId in listOf("s0-diagnose", "s4-challenge", "s4-ethics")) {
            val r = store.replacementFor(unitId)
            assertNotNull("$unitId must have a replacement", r)
            r!!
            assertTrue("replacement text must be substantial", r.text.split(Regex("\\s+")).size >= 600)
            assertTrue("provenance must carry the license", r.provenance.contains("CC BY-SA 4.0"))
            assertTrue("provenance must name the human source", r.provenance.contains("Wikipedia"))
            assertTrue("replacement must bring its own items", r.questions.isNotEmpty())
            r.questions.forEach { q ->
                assertTrue(q.options.size >= 3)
                assertTrue(q.correctIndex in q.options.indices)
                assertEquals(q.options.distinct().size, q.options.size)
            }
        }
    }

    @Test
    fun nonPilotUnitKeepsItsText() {
        assertNull(store.replacementFor("s3-negotiate"))
        assertNull(store.replacementFor("no-such-unit"))
    }

    @Test
    fun replacementTextsContainNoAiMarkers() {
        for (unitId in listOf("s0-diagnose", "s4-challenge", "s4-ethics")) {
            val r = store.replacementFor(unitId)!!
            assertTrue(!r.text.contains("KI-generiert"))
        }
    }
}
