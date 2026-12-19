package com.example.ui.screens

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.unit.Density
import com.example.data.curriculum.SpokenClipLoader
import com.example.ui.theme.GermanC1Theme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w360dp-h780dp-xxhdpi")
class SatzordnungRoomHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @Test fun originalWordsKeepOrderAndFailureIsUnscored() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        System.getProperty("sonare.host.diktatAssets")?.let { assets ->
            val add = android.content.res.AssetManager::class.java.getDeclaredMethod("addAssetPath", String::class.java)
            check((add.invoke(context.assets, assets) as Int) > 0)
        }
        val items = SpokenClipLoader.load(context).sortedBy { it.textDe.split(Regex("\\s+")).size }.take(2)
        val reference = items.first().textDe.trim().split(Regex("\\s+"))
        val words = shuffledWords(items.first())
        val clicked = mutableSetOf<Int>()
        val recording = mutableListOf<Pair<DiktatAudioCue, (DiktatAudioState) -> Unit>>()
        val audio = object : DiktatAudio {
            override fun play(cue: DiktatAudioCue, onState: (DiktatAudioState) -> Unit) {
                recording.add(cue to onState); onState(DiktatAudioState.Loading)
            }
            override fun stop() = Unit
        }
        fun snap(name: String) = compose.runOnIdle {
            val dir = System.getProperty("sonare.host.diktatFrames")?.let(::File) ?: return@runOnIdle
            check(dir.isDirectory || dir.mkdirs())
            val view = compose.activity.window.decorView
            val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(image))
            File(dir, "$name.png").outputStream().use {
                check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
            image.recycle()
        }
        var visibleItems by mutableStateOf(items)
        val restore = StateRestorationTester(compose)
        restore.setContent {
            val d = LocalDensity.current
            GermanC1Theme { CompositionLocalProvider(LocalDensity provides Density(d.density, 2f)) {
                SatzordnungRoom({}, visibleItems, audio = audio)
            } }
        }
        val back = compose.onNodeWithTag("laneh-back").assertIsDisplayed()
        val anchor = back.fetchSemanticsNode().boundsInRoot
        val play = compose.onNodeWithTag("satzordnung-play").performScrollTo().performClick()
        compose.runOnIdle { recording.last().second(DiktatAudioState.Failed) }
        compose.onNodeWithTag("satzordnung-skip").performScrollTo().assertIsDisplayed()
        snap("01-satzordnung-failed-200")
        reference.forEach { word ->
            val selected = words.indices.first { words[it] == word && it !in clicked }
            compose.onNodeWithTag("satzordnung-word-$selected").performScrollTo().performClick()
            clicked += selected
        }
        val check = compose.onNodeWithTag("satzordnung-check").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithTag("satzordnung-undo").performScrollTo().performClick()
        compose.onNodeWithTag("satzordnung-built").performScrollTo().assertTextEquals(reference.dropLast(1).joinToString(" "))
        compose.onNodeWithTag("satzordnung-word-${clicked.last()}").performScrollTo().performClick()
        play.performScrollTo().performClick()
        play.performScrollTo().performClick()
        compose.runOnIdle { recording.last().second(DiktatAudioState.Heard) }
        check.assertIsNotEnabled()
        play.performScrollTo().performClick()
        compose.runOnIdle { assertEquals("spoken_clips/${items.first().audioFile}", recording.last().first.path); recording.last().second(DiktatAudioState.Playing) }
        check.assertIsNotEnabled()
        compose.runOnIdle { recording.last().second(DiktatAudioState.Heard) }
        check.performScrollTo().assertIsEnabled().performClick()
        compose.onNodeWithTag("satzordnung-result").assertTextEquals("Wie im Begleittext.").assertIsDisplayed()
        restore.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("satzordnung-result").performScrollTo().assertTextEquals("Wie im Begleittext.")
        compose.onNodeWithTag("satzordnung-next").performScrollTo().assertIsDisplayed()
        snap("02-satzordnung-result-200")
        compose.runOnIdle {
            visibleItems = listOf(items.first().copy(textDe = items.first().textDe + " Heute.")) + items.drop(1)
        }
        check.performScrollTo().assertIsNotEnabled()
        compose.onNodeWithTag("satzordnung-result").assertDoesNotExist()
        play.performScrollTo().performClick()
        compose.runOnIdle { recording.last().second(DiktatAudioState.Failed) }
        compose.onNodeWithTag("satzordnung-skip").performScrollTo().performClick()
        compose.onNodeWithTag("satzordnung-play").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("satzordnung-built").assertTextEquals("Tippe unten auf Wörter.")
        compose.onNodeWithTag("satzordnung-result").assertDoesNotExist()
        assertEquals(anchor, back.fetchSemanticsNode().boundsInRoot)
        println("SATZORDNUNG_HOST_PASS original=${items.first().id} next=${items.last().id} font=200 playback=injected")
    }
}
