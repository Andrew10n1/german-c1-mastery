package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleVariantsAssetTest {
    private val root: JSONObject = JSONObject(
        ApplicationProvider.getApplicationContext<Context>().assets
            .open("c1_example_variants.json").bufferedReader().use { it.readText() }
    )
    private val rows = root.getJSONArray("variants").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }

    @Test fun `file carries honest provenance and review status`() {
        assertTrue(root.getString("provenance").contains("self-authored"))
        assertTrue(root.getString("provenance").contains("pending human review"))
        assertEquals("pending human review", root.getString("review"))
    }

    @Test fun `every row is complete and ids are unique`() {
        assertTrue(rows.size >= 30)
        assertEquals(rows.size, rows.map { it.getString("id") }.toSet().size)
        rows.forEach {
            assertTrue(it.getString("lemma").isNotBlank())
            assertTrue(it.getString("senseEn").isNotBlank())
            assertTrue(it.getString("exampleDe").trim().length >= 15)
            assertTrue(it.getString("provenance").startsWith("self-authored"))
        }
    }

    @Test fun `no sentence repeats and every lemma has at least three senses`() {
        assertEquals(rows.size, rows.map { it.getString("exampleDe") }.toSet().size)
        rows.groupBy { it.getString("lemma") }.forEach { (lemma, list) ->
            assertTrue("$lemma has ${list.size} senses", list.size >= 3)
            assertEquals("$lemma repeats a sense", list.size, list.map { it.getString("senseEn") }.toSet().size)
        }
    }
}
