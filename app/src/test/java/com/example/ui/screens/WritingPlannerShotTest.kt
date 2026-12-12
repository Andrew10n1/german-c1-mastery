package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.example.SonareRobolectricTestRunner
import com.example.ui.components.visuallearning.ArgumentBlock
import com.example.ui.components.visuallearning.ArgumentBlockKind
import com.example.ui.components.visuallearning.WritingStructureCard
import com.example.ui.components.visuallearning.WritingStructureData
import com.example.ui.components.visuallearning.rubricDimensionIds
import com.example.ui.components.visuallearning.RubricDimension
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** Renders the writing planner (argument outline + revision checklist) with neutral test data. */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h1500dp-xxhdpi")
class WritingPlannerShotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun plannerPhone() {
        compose.mainClock.autoAdvance = false
        val data = WritingStructureData(
            topicDe = "Testthema",
            promptDe = "Testaufgabe",
            requiredRegisterDe = "formell",
            minWords = 150,
            targetCollocations = emptyList(),
            blocks = listOf(
                ArgumentBlock(ArgumentBlockKind.INTRODUCTION, "Einleitung — Thema und These", "Beschreibe das Thema der Aufgabe in einem Satz.", "In diesem Text geht es um … Zunächst ist festzuhalten, dass …"),
                ArgumentBlock(ArgumentBlockKind.ARGUMENT, "Argument — eigene Position", "Formuliere deine These und begründe sie in eigenen Worten.", "Meiner Ansicht nach … / Zwar …, allerdings …"),
                ArgumentBlock(ArgumentBlockKind.EVIDENCE, "Beleg — Beispiele und Kollokationen", "Stütze dein Argument mit einem konkreten Beispiel.", "Ein Beispiel dafür ist … / Das zeigt sich etwa daran, dass …"),
                ArgumentBlock(ArgumentBlockKind.CONCLUSION, "Schluss — Fazit und Ausblick", "Fasse deine Position zusammen, ohne neue Argumente einzuführen.", "Zusammenfassend lässt sich sagen, dass …")
            ),
            cohesionMarkers = emptyList(),
            registerChanges = emptyList(),
            dimensions = rubricDimensionIds().map { (id, label) -> RubricDimension(id, label, null, "") }
        )
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg).padding(18.dp)) {
                    WritingStructureCard(data = data)
                }
            }
        }
        repeat(3) {
            compose.mainClock.advanceTimeBy(400)
            compose.waitForIdle()
        }
        compose.onNodeWithTag("writing_argument_planner").assertExists()
        compose.onNodeWithTag("writing_planner_step_4").assertExists()

        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "writing_planner_390.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
