package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.GrammarBankLoader
import com.example.domain.model.ErrorArchetype
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class GrammarBankLoaderTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun shippedBank_loadsAtLeastSixtyItems_withValidAnswers() {
        val items = GrammarBankLoader.load(context)
        assertTrue(items.size >= 60)
        assertEquals(items.size, items.map { it.id }.toSet().size)
        items.forEach {
            assertEquals(4, it.options.size)
            assertTrue(it.correctIndex in it.options.indices)
            assertTrue(it.promptDe.isNotBlank() && it.explanationDe.isNotBlank())
        }
    }

    @Test
    fun badItemsAreSkipped_notFatal() {
        val json = JSONObject(
            """{"topics":[{"id":"t","titleDe":"T","pillar":"SATZGEFUEGE","items":[
              {"id":"a","difficulty":2,"promptDe":"p","options":["1","2","3","4"],"correctIndex":1,"explanationDe":"e"},
              {"id":"b","difficulty":2,"promptDe":"p","options":["1","1","3","4"],"correctIndex":1,"explanationDe":"e"},
              {"id":"c","difficulty":2,"promptDe":"p","options":["1","2","3","4"],"correctIndex":9,"explanationDe":"e"}
            ]}]}"""
        )
        val items = GrammarBankLoader.parse(json)
        assertEquals(listOf("a"), items.map { it.id })
        assertEquals(ErrorArchetype.WORD_ORDER_KLAMMER, items[0].archetype)
    }
}
