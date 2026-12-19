package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import com.example.SonareRobolectricTestRunner
import com.example.data.local.CachedArticleBodyEntity
import com.example.domain.wordsightings.SavedWord
import com.example.ui.theme.GermanC1Theme
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h820dp-xxhdpi")
class WordSightingsSourceHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun sourceOnlyShelfOpensExactExcerptAndRetainsBackAt200Percent() {
        val link = "https://example.invalid/original"
        val quote = "Die Reform verändert viele Abläufe, weil die einzelnen Behörden ihre Verfahren gemeinsam auf einen neuen Stand bringen müssen."
        val words = listOf(SavedWord("Reform"))
        val cached = CachedArticleBodyEntity(link, "Zwei Schritte der Anpassung", "Lokales Quellenbeispiel", quote, "")
        val rows = findCachedSightings(words, listOf(cached), emptyMap())
        assertEquals(1, rows.sourcesRead)
        assertEquals(quote, rows.sightings.single().sentence)
        assertEquals(0L, rows.sightings.single().publishedEpochSec)
        assertEquals(0, findCachedSightings(words, listOf(cached.copy(body = "")), emptyMap()).sourcesRead)
        assertNull(sightingSourceLink("javascript:alert(1)"))
        assertNull(sightingSourceLink("https://fake-identity@example.invalid/original"))
        val calls = mutableListOf<String>()
        val status = mutableStateOf<WordSightingsLoad>(WordSightingsLoad.Unreadable)
        var exits = 0
        compose.setContent {
            GermanC1Theme {
                val d = LocalDensity.current
                val handler = object : UriHandler {
                    override fun openUri(uri: String) { calls += uri }
                }
                CompositionLocalProvider(LocalDensity provides Density(d.density, 2f), LocalUriHandler provides handler) {
                    WordSightingsRoom(status.value, { exits++ }, retry = { status.value = rows })
                }
            }
        }
        val back = compose.onNodeWithTag("sighting_back").assertIsDisplayed()
        val pinned = back.fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("sighting_retry").performScrollTo().performClick()
        val row = compose.onNodeWithTag("sighting_row_0").performScrollTo().assertIsDisplayed()
        val shelf = row.fetchSemanticsNode().boundsInRoot
        snap("01-sighting-shelf-200")
        row.performClick()
        compose.onNodeWithTag("sighting_quote").performScrollTo().assertTextEquals(quote)
        assertEquals(pinned, back.fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithTag("sighting-source-link").performScrollTo().performClick()
        snap("02-sighting-original-200")
        back.performClick()
        assertEquals(shelf, row.fetchSemanticsNode().boundsInRoot)
        compose.runOnIdle { assertEquals(listOf(link), calls); assertEquals(0, exits) }
        println("SONARE_WORD_SIGHTINGS_HOST_OK cacheOnly=true preservedQuote=true localRetry=true sourceLinkExact=true font=200")
    }

    private fun snap(name: String) {
        val out = System.getProperty("sonare.host.sightingFrames") ?: return
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(out, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }
}
