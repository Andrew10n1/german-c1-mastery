package com.example.data.curriculum

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.resource.GermanLearningResourceDiscovery
import com.example.domain.model.UnitVisualMotionStyle
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

/** Audit F1-F3 (2 Dec 2026, Instinct): one bad enum token must not drop its whole collection. */
@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class ContentGuardsTest {
    private fun asset(name: String): JSONObject {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return JSONObject(context.assets.open(name).bufferedReader().use { it.readText() })
    }

    @Test
    fun badFeedFormatSkipsOnlyThatFeed() {
        val root = asset("c1_content_sources.json")
        val (okFeeds, okCurated) = GermanLearningResourceDiscovery.parseSourcesRoot(asset("c1_content_sources.json"))
        root.getJSONArray("feeds").getJSONObject(0).put("format", "NOT_A_FORMAT")
        root.getJSONArray("curatedResources").getJSONObject(0).put("format", "NOT_A_FORMAT")
        val (feeds, curated) = GermanLearningResourceDiscovery.parseSourcesRoot(root)
        assertEquals(okFeeds.size - 1, feeds.size)
        assertEquals(okCurated.size - 1, curated.size)
    }

    @Test
    fun badMotionStyleFallsBackAndBadRoleSpanIsSkipped() {
        val root = asset("c1_repo_bundle.json")
        val deck = root.getJSONObject("visualLessonDecks").getJSONObject("s0-profile")
        deck.getJSONObject("motion").put("style", "NOT_A_STYLE")
        val before = deck.getJSONObject("surgery").getString("before")
        val words = before.split(" ")
        val spans = org.json.JSONArray()
        spans.put(JSONObject().put("text", words[0]).put("role", "SUBJEKT"))
        spans.put(JSONObject().put("text", words[1]).put("role", "NOT_A_ROLE"))
        deck.getJSONObject("surgery").put("beforeSpans", spans)
        val decks = RepoBundleLoader.parseVisualDecks(root)
        val parsed = decks["s0-profile"]
        assertNotNull(parsed)
        assertEquals(UnitVisualMotionStyle.FLOW, parsed!!.motionSpec.style)
        assertEquals(1, parsed.surgery.beforeSpans.size)
    }
}
