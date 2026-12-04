package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.model.C1Pillar
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Human-sentence attribution for the rebuilt vocab batches (4 Dec 2026, Instinct): per the owner
 * directive the machine-written example sentences are replaced by attributed human ones, so every
 * card in c1_vocab_ext_*.json must carry its source (Tatoeba or Wiktionary) per card.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VocabExtAttributionTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private val batches = listOf(
        "c1_vocab_ext_001.json", "c1_vocab_ext_002.json", "c1_vocab_ext_003.json", "c1_vocab_ext_004.json",
        "c1_vocab_ext_005.json", "c1_vocab_ext_006.json", "c1_vocab_ext_007.json", "c1_vocab_ext_008.json",
        "c1_vocab_ext_009.json", "c1_vocab_ext_B001.json", "c1_vocab_ext_B002.json", "c1_vocab_ext_B003.json",
        "c1_vocab_ext_C001.json", "c1_vocab_ext_C002.json", "c1_vocab_ext_C003.json", "c1_vocab_ext_C004.json",
        "c1_vocab_ext_C005.json", "c1_vocab_ext_C006.json", "c1_vocab_ext_C007.json", "c1_vocab_ext_C008.json"
    )

    /** Lane B data gap (reported 4 Dec 2026): these three cards ship without exampleAuthor. */
    private val blankAuthorKnown = setOf("xv_B001_084", "xv_B003_008", "xv_B003_032")

    private val licences = setOf("CC BY 2.0 FR", "CC BY-SA 4.0", "CC0 1.0")

    private fun cards(name: String) = JSONObject(context.assets.open(name).bufferedReader().use { it.readText() })
        .getJSONArray("vocabCards").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }

    @Test
    fun everyCardCarriesSentenceAttribution() {
        batches.flatMap { cards(it) }.forEach { c ->
            val id = c.getString("id")
            assertTrue("source $id", c.getString("exampleSource").isNotBlank())
            val url = c.getString("exampleUrl")
            assertTrue("url $id: $url", url.startsWith("https://tatoeba.org/") || url.startsWith("https://de.wiktionary.org/"))
            assertTrue("licence $id: ${c.getString("exampleLicence")}", c.getString("exampleLicence") in licences)
            assertTrue("selection $id", c.getString("exampleSelection").isNotBlank())
            assertTrue("author $id", id in blankAuthorKnown || c.getString("exampleAuthor").isNotBlank())
        }
    }

    @Test
    fun everyPillarValueMapsToAC1Pillar() {
        val names = C1Pillar.entries.map { it.name }.toSet()
        batches.flatMap { cards(it) }.forEach { c ->
            val p = c.getString("pillar")
            assertTrue("unknown pillar $p on ${c.getString("id")}", p.uppercase() in names)
        }
    }
}
