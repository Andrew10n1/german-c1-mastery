package com.example.ui.screens

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.SonareRobolectricTestRunner
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CurriculumCoverageSectionHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private fun node(tag: String) = compose.onNodeWithTag(tag)
    private fun waitFor(tag: String) = compose.waitUntil(10_000L) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    private fun text(value: String) = compose.onNodeWithText(value).performScrollTo().assertIsDisplayed()
    private fun snap(name: String) {
        val dir = System.getProperty("sonare.host.coverageFrames")?.let(::File) ?: return
        check(dir.isDirectory || dir.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(frame))
            File(dir, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }
    private fun show(read: (Context) -> CoverageIndex): StateRestorationTester {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                GermanC1Theme {
                    val palette = LocalVibePalette.current
                    Column(Modifier.fillMaxSize().background(palette.imprintStageBg).verticalScroll(rememberScrollState()).padding(18.dp)) {
                        CurriculumCoverageSection(read)
                    }
                }
            }
        }
        return restoration
    }

    @Test fun installedSyllabusRecoversFromReadFailureAndExpandsTheExact46EntriesAtLargeText() {
        val context = RuntimeEnvironment.getApplication()
        System.getProperty("sonare.host.coverageAssets")?.let { path ->
            check((android.content.res.AssetManager::class.java.getDeclaredMethod("addAssetPath", String::class.java)
                .invoke(context.assets, path) as Int) > 0)
        }
        val actual = installedCoverage(context)
        val loads = AtomicInteger()
        val restoration = show { if (loads.incrementAndGet() == 1) throw IOException("fixture") else installedCoverage(it) }
        waitFor("coverage_retry")
        node("coverage_unit_strip").assertDoesNotExist()
        node("coverage_retry").performScrollTo().assertIsDisplayed()
        snap("01-coverage-retry-200")
        node("coverage_retry").performClick()
        waitFor("coverage_units")
        assertEquals(2, loads.get())
        node("coverage_units").performScrollTo().assertTextEquals("46 von 46 Einheiten mit Kann-Beschreibung")
        text("21 von 21")
        text("25 von 25")
        node("coverage_scope").performScrollTo().assertIsDisplayed()
        snap("02-coverage-installed-200")
        val lastId = actual.unitTitles.keys.last()
        node("coverage_unit_$lastId").assertDoesNotExist()
        node("fortschritt_curriculum_show_all").performScrollTo().performClick()
        node("coverage_unit_$lastId").performScrollTo().assertTextEquals(actual.mapped.getValue(lastId).ability)
        restoration.emulateSavedInstanceStateRestore()
        waitFor("coverage_unit_$lastId")
        node("fortschritt_curriculum_show_all").performScrollTo().performClick()
        node("coverage_unit_$lastId").assertDoesNotExist()
    }

    @Test fun aGapAndAnOrphanAreNotCountedAsCoveredAndDenominatorsDoNotGrow() {
        val units = """{"visualLessonDecks":{"id":"stray-before"},"curriculumUnits":[{"id":"u1","title":"Ein Thema","content":{"id":"not-a-unit"}},{"id":"u2","title":"Zweite Einheit"}],"after":{"id":"stray-after"}}"""
        val map = """{"grammarSyllabus":[{"id":"g1","de":"Artikel"},{"id":"g2","de":"Nebensätze"}],"functionSyllabus":[{"id":"f1","de":"Einwände formulieren"}],"units":{"u1":{"ability":"Ich kann Artikel wählen.","grammarTopicIds":["g1"],"functionIds":[]},"orphan":{"ability":"Nicht im Paket","grammarTopicIds":["g2"],"functionIds":["f1"]}}}"""
        val report = readCoverageIndex(map, units)
        assertEquals(listOf("u1", "u2"), report.unitTitles.keys.toList())
        assertEquals(listOf("orphan"), report.report.orphanMappingIds)
        show { report }
        waitFor("coverage_gaps")
        text("1 von 2")
        text("0 von 1")
        node("coverage_gaps").performScrollTo().assertTextContains("Nebensätze, Einwände formulieren", substring = true)
        node("coverage_units_without_ability").assertTextContains("Zweite Einheit", substring = true)
        node("coverage_unit_orphan").assertDoesNotExist()
    }
}
