package com.example.ui.screens

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.domain.alltag.AlltagExpression
import com.example.domain.alltag.AlltagLibrary
import com.example.domain.alltag.AlltagPack
import com.example.domain.alltag.AlltagSense
import com.example.domain.alltag.AlltagSituation
import com.example.domain.lebenstag.LifeDay
import com.example.domain.lebenstag.LifeDayBook
import com.example.domain.lebenstag.LifeScene
import com.example.domain.lebenstag.SceneLine
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class EverydayRoomDeviceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun nativePhraseRoomAndDayPickerShareFixedBackWithoutSpeechOrNetwork() {
        val lib = AlltagLibrary(packs = listOf(AlltagPack("arbeit", "Arbeit", listOf(AlltagSituation("raum", "Im Raum")))),
            functions = emptyList(), expressions = listOf(AlltagExpression("test", "vor Ort", "redewendung", "Redewendung", "",
                listOf("arbeit"), listOf("raum"), emptyList(), "", listOf(AlltagSense("dort", listOf("dort"), emptyList())))))
        val part = LifeScene(id = "test-scene", kind = "szene", time = "10:20", place = "Im Raum", pack = "arbeit", situation = "raum",
            functions = emptyList(), setup = "Der Raum ist heute frei.", lines = listOf(SceneLine("Testfigur", "Kommst du mit?")),
            gist = null, task = "Antworte kurz.", partnerRole = "Testfigur", phrases = emptyList())
        val book = LifeDayBook("ki", "Lokale Testszene", listOf(LifeDay("test-day", "Ein Tag", "Im Raum", listOf(1), "Ein Tag hier.", listOf(part))))
        val day = mutableStateOf(false)
        compose.setContent {
            EditorialCityCameraHost(if (day.value) EditorialCityRoom.EVERYDAY_DAY else EditorialCityRoom.EVERYDAY_STREET) {
                if (day.value) LebenstageScreen(onBack = { day.value = false }, backend = null, hasKey = { false },
                    isoWeekday = 1, loadBook = { book }, loadLibrary = { lib })
                else AlltagsdeutschScreen(onBack = {}, onOpenLebenstage = { day.value = true }, loadLibrary = { lib })
            }
        }
        fun await(tag: String) = compose.waitUntil(8_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        await("alltag_open_lebenstage")
        val sourceBack = compose.onNodeWithTag("alltag_back").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("alltag_open_lebenstage").performScrollTo().performClick()
        await("lebenstag_day_test-day")
        val dayBack = compose.onNodeWithTag("lebenstag_back").assertIsDisplayed()
        assertEquals(sourceBack, dayBack.fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithTag("lebenstag_day_test-day").performScrollTo().performClick()
        await("lebenstag_scene_time")
        assertEquals(sourceBack, dayBack.fetchSemanticsNode().boundsInRoot)
        dayBack.performClick()
        await("lebenstag_day_test-day")
        dayBack.performClick()
        await("alltag_open_lebenstage")
    }
}
