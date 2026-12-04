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
class VocabExtBatchIntegrityTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun batch001_isWellFormedAndUnique() {
        val root = JSONObject(context.assets.open("c1_vocab_ext_001.json").bufferedReader().use { it.readText() })
        val arr = root.getJSONArray("vocabCards")
        assertEquals(120, arr.length())
        val ids = (0 until arr.length()).map { arr.getJSONObject(it).getString("id") }
        assertEquals("duplicate ids", ids.size, ids.toSet().size)
        val expr = (0 until arr.length()).map { arr.getJSONObject(it).getString("expression").trim().lowercase() }
        assertEquals("duplicate expressions", expr.size, expr.toSet().size)
        (0 until arr.length()).map { arr.getJSONObject(it) }.forEach { c ->
            val id = c.getString("id")
            assertTrue("blank expression $id", c.getString("expression").isNotBlank())
            assertTrue("blank meaning $id", c.getString("meaningEn").isNotBlank())
            assertTrue("blank example $id", c.getString("exampleDe").isNotBlank())
            assertTrue("blank register $id", c.getString("register").isNotBlank())
            assertTrue("id prefix $id", id.startsWith("xv_"))
        }
    }

    @Test
    fun batch001_doesNotCollideWithDeckExpressions() {
        val deck = JSONObject(context.assets.open("c1_year_chunks_probes.json").bufferedReader().use { it.readText() })
            .getJSONArray("vocabCards")
        val deckExpr = (0 until deck.length()).map { deck.getJSONObject(it).getString("expression").trim().lowercase() }.toSet()
        val arr = JSONObject(context.assets.open("c1_vocab_ext_001.json").bufferedReader().use { it.readText() })
            .getJSONArray("vocabCards")
        (0 until arr.length()).map { arr.getJSONObject(it).getString("expression").trim().lowercase() }.forEach {
            assertTrue("collides with deck: $it", it !in deckExpr)
        }
    }
}
