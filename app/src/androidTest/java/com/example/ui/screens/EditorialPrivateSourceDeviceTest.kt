package com.example.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import com.example.domain.engine.MySourceStore
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class EditorialPrivateSourceDeviceTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val temp = TemporaryFolder()

    @Test fun localShelfAndReaderPinBackWithoutSendingTextOrImportingAnything() {
        val store = MySourceStore(temp.newFolder("private-source-test"))
        val paragraph = "Die Besucherinnen und Besucher haben im Rathaus darüber gesprochen, wie sich der Platz im Winter nutzen lässt. " +
            "Weil noch Geld für neue Bänke übrig war, wollten sie zuerst Kinder und ältere Nachbarinnen nach ihrer Meinung fragen."
        val source = (store.add("Ein Platz für alle", null, "eingefügter Text", paragraph, false) as MySourceStore.AddResult.Added).source
        var exits = 0
        compose.setContent {
            EditorialCityCameraHost(EditorialCityRoom.READING_ROOM) {
                MeineQuellenScreen(onBack = { exits++ }, store = store, importer = { error("No import in the test") })
            }
        }
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("meine_quellen_list").fetchSemanticsNodes().isNotEmpty() }
        val back = compose.onNodeWithTag("meine_quellen_back").assertIsDisplayed()
        val pinned = back.fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("meine_quellen_list").performScrollToNode(hasTestTag("meine_quellen_item_${source.id}"))
        compose.onNodeWithTag("meine_quellen_item_${source.id}").performClick()
        val readerBack = compose.onNodeWithTag("meine_quellen_reader_back").assertIsDisplayed()
        assertEquals(pinned, readerBack.fetchSemanticsNode().boundsInRoot)
        compose.onNodeWithTag("meine_quellen_info_btn").assertIsDisplayed()
        compose.onNodeWithTag("meine_quellen_provenance").assertIsDisplayed()
        readerBack.performClick()
        compose.onNodeWithTag("meine_quellen_item_${source.id}").assertIsDisplayed()
        assertEquals(pinned, back.fetchSemanticsNode().boundsInRoot)
        assertEquals(0, exits)
    }
}
