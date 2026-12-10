package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class VocabExtBatchIntegrityTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun batch(name: String) = JSONObject(context.assets.open(name).bufferedReader().use { it.readText() })
        .getJSONArray("vocabCards")

    @Test
    fun allBatches_haveNoDuplicateIdsAndPerBatchUniqueExpressions() {
        // 4 Dec 2026 (owner pick via Main): the human-sentence rebuilds legitimately repeat
        // expressions across batches (e.g. numbered vs C batches); the loader dedupes by
        // expression, first wins. Global invariant on ids, expressions unique within each batch.
        val batches = listOf("c1_vocab_ext_001.json", "c1_vocab_ext_002.json", "c1_vocab_ext_003.json", "c1_vocab_ext_004.json", "c1_vocab_ext_005.json", "c1_vocab_ext_006.json", "c1_vocab_ext_007.json", "c1_vocab_ext_008.json", "c1_vocab_ext_009.json", "c1_vocab_ext_B001.json", "c1_vocab_ext_B002.json", "c1_vocab_ext_B003.json", "c1_vocab_ext_C001.json", "c1_vocab_ext_C002.json", "c1_vocab_ext_C003.json", "c1_vocab_ext_C004.json", "c1_vocab_ext_C005.json", "c1_vocab_ext_C006.json", "c1_vocab_ext_C007.json", "c1_vocab_ext_C008.json", "c1_vocab_ext_C009.json", "c1_vocab_ext_C010.json", "c1_vocab_ext_C011.json")
        val all = batches.flatMap { n ->
            val a = batch(n); (0 until a.length()).map { a.getJSONObject(it) }
        }
        assertEquals(4266, all.size)
        assertEquals(all.size, all.map { it.getString("id") }.toSet().size)
        batches.forEach { n ->
            val expr = batch(n).let { a -> (0 until a.length()).map { a.getJSONObject(it).getString("expression").trim().lowercase() } }
            assertEquals("duplicate expressions in $n", expr.size, expr.toSet().size)
        }
    }

    @Test
    fun batch002_isWellFormed() {
        val arr = batch("c1_vocab_ext_002.json")
        assertEquals(197, arr.length())
        (0 until arr.length()).map { arr.getJSONObject(it) }.forEach { c ->
            val id = c.getString("id")
            assertTrue("blank expression $id", c.getString("expression").isNotBlank())
            assertTrue("blank meaning $id", c.getString("meaningEn").isNotBlank())
            assertTrue("blank example $id", c.getString("exampleDe").isNotBlank())
            assertTrue("id prefix $id", id.startsWith("xv_"))
        }
    }

    @Test
    fun batch001_isWellFormedAndUnique() {
        val arr = batch("c1_vocab_ext_001.json")
        assertEquals(119, arr.length())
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
