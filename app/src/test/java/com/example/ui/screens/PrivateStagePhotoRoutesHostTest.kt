package com.example.ui.screens

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.core.app.ActivityOptionsCompat
import com.example.SonareRobolectricTestRunner
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.NativeArticle
import com.example.domain.model.C1Pillar
import com.example.ui.ArticleReaderUiState
import com.example.ui.components.LocalInAppWebArticleEnabled
import com.example.ui.components.WordLookupUiState
import com.example.ui.components.variedPillarHero
import com.example.ui.ds.LocalSonareReveal
import com.example.ui.photos.LocalPrivateStagePhotos
import com.example.ui.photos.PrivateStagePhoto
import com.example.ui.photos.PrivateStagePhotoEnvironment
import com.example.ui.photos.PrivateStagePhotoSlot
import com.example.ui.theme.GermanC1Theme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.Shadows

@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w355dp-h809dp-xxhdpi")
class PrivateStagePhotoRoutesHostTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private fun tag(name: String) = compose.onNodeWithTag(name)
    private fun waitForTag(name: String) = compose.waitUntil(8_000) { compose.onAllNodesWithTag(name, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }

    @Test fun pickerCopiesOnlyTheChosenSlotAndCancelOrKeepDoesNotChangeIt() {
        val fixture = fixture("picker", Color.rgb(48, 90, 90))
        val uri = Uri.parse("content://stage-photo-fixture/photo")
        Shadows.shadowOf(compose.activity.contentResolver).registerInputStreamSupplier(uri) { fixture.copy.inputStream() }
        val requests = arrayListOf<Int>()
        val registry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
                assertEquals("image/*", input)
                requests += requestCode
            }
        }
        val owner = object : ActivityResultRegistryOwner { override val activityResultRegistry = registry }
        show {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                PrivateStagePhotoEnvironment("Muster") {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { ProfilePrivateStagePhotos() }
                }
            }
        }
        val first = tag("private_pick_today-first").performScrollTo().assertTextContains("Foto wählen")
        first.performClick()
        compose.runOnIdle { registry.dispatchResult(requests.last(), Activity.RESULT_CANCELED, null) }
        first.assertTextContains("Foto wählen")
        first.performClick()
        compose.runOnIdle { registry.dispatchResult(requests.last(), Activity.RESULT_OK, Intent().setData(uri)) }
        waitForTag("private_remove_today-first")
        val remove = tag("private_remove_today-first").performScrollTo().assertIsDisplayed()
        first.assertTextContains("Foto ersetzen")
        tag("private_pick_today-second").assertTextContains("Foto wählen")
        snap("01-picker-saved-selection-200")
        remove.performClick()
        tag("private_stage_remove_dismiss").performClick()
        remove.assertExists()
        remove.performClick()
        tag("private_stage_remove_confirm").performClick()
        compose.waitUntil(8_000) { compose.onAllNodesWithTag("private_remove_today-first").fetchSemanticsNodes().isEmpty() }
        first.assertTextContains("Foto wählen")
        assertTrue(fixture.copy.isFile)
        compose.runOnIdle { assertEquals(2, requests.size) }
    }

    @Test fun heuteReplacesItsStockLayerAndReturnsToItWhenTheExactSlotIsRemoved() {
        val stock = requireNotNull(variedPillarHero(C1Pillar.RHETORIK, "fixture-stock"))
        val first = fixture("first", Color.rgb(150, 107, 75))
        val second = fixture("second", Color.rgb(64, 111, 138))
        val photos = mutableStateOf(mapOf(PrivateStagePhotoSlot.TODAY_FIRST to first, PrivateStagePhotoSlot.TODAY_SECOND to second))
        val selected = mutableStateOf(PrivateStagePhotoSlot.TODAY_FIRST)
        var opened = 0
        show {
            CompositionLocalProvider(LocalPrivateStagePhotos provides photos.value) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    HeuteCover("Heute", "Natürlich sprechen", "", "Beginnen", { opened++ },
                        onOpenProfile = {}, onOpenCoach = {}, hero = stock, photoSlot = selected.value)
                }
            }
        }
        waitForTag("heute_private_stage_photo")
        tag("heute_subject_pane").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Eigenes Foto").assertExists()
        snap("02-heute-first-synthetic-200")
        compose.runOnIdle { selected.value = PrivateStagePhotoSlot.TODAY_SECOND }
        waitForTag("heute_private_stage_photo")
        snap("03-heute-second-synthetic-200")
        compose.runOnIdle { photos.value = mapOf(PrivateStagePhotoSlot.TODAY_FIRST to first) }
        tag("heute_private_stage_photo").assertDoesNotExist()
        compose.onNodeWithText(stock.credit).assertExists()
        compose.onNodeWithText("Beginnen").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, opened) }
    }

    @Test fun studioListeningAndEligibleReaderReplaceStockWithoutClaimingPublisherProvenance() {
        val photos = mapOf(PrivateStagePhotoSlot.LISTENING to fixture("listen", Color.rgb(48, 90, 85)),
            PrivateStagePhotoSlot.READER_CITY to fixture("reader", Color.rgb(114, 70, 68)))
        val source = GermanLearningResource("fixture-city", "Architektur am Abend", "Beispielredaktion", "https://example.invalid/urban",
            GermanResourceFormat.ARTICLE, "", null, emptySet(), "", heroDomain = "ENVIRONMENT_URBAN")
        val current = mutableStateOf(source)
        val reading = mutableStateOf(false)
        var listen = 0
        show {
            CompositionLocalProvider(LocalPrivateStagePhotos provides photos, LocalInAppWebArticleEnabled provides false) {
                if (reading.value) {
                    val article = current.value
                    ArticleReaderOverlay(ArticleReaderUiState.Ready(NativeArticle(article.title,
                        "Die Fassaden der alten Häuser prägen die Stadt. Ihre Geschichte reicht bis heute.", article.url), article),
                        wordLookupState = WordLookupUiState.Idle, onWordTapped = { _, _, _, _ -> },
                        onSaveTappedWord = {}, onDismissWordSheet = {}, onClose = {}, onOpenOriginal = {})
                } else StudioScreen(0, 0, null, null, onStartSpeaking = {}, onStartListening = { listen++ },
                    onStartReading = {}, onStartWriting = {}, onReviewDue = {}, onOpenExam = {}, onOpenCurriculum = {})
            }
        }
        tag("studio_start_listening").performScrollTo().assertIsDisplayed()
        waitForTag("studio_listening_private_photo")
        snap("04-studio-listening-synthetic-200")
        tag("studio_start_listening").performClick()
        compose.runOnIdle { assertEquals(1, listen); reading.value = true }
        waitForTag("article_private_hero")
        tag("article_art_provenance").performScrollTo().assertTextContains("EIGENES FOTO · NICHT VOM ANBIETER").assertIsDisplayed()
        snap("05-reader-private-synthetic-200")
        compose.runOnIdle { current.value = source.copy(title = "Das Klima im Wandel") }
        tag("article_private_hero").assertDoesNotExist()
        tag("article_atmospheric_hero").assertExists()
        assertFalse(privateReaderPhotoEligible(source.heroDomain, source.title, "https://example.invalid/image.jpg", null))
        assertFalse(privateReaderPhotoEligible(source.heroDomain, source.title, null, "https://example.invalid/lead.jpg"))
    }

    private fun fixture(name: String, color: Int): PrivateStagePhoto {
        val file = File(compose.activity.cacheDir, "synthetic-$name.jpg")
        val bitmap = Bitmap.createBitmap(480, 320, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(color)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.rgb(28, 32, 46) }
        for (i in 0..6) canvas.drawRect(18f + i * 73f, 145f - i * 9f, 66f + i * 73f, 300f, paint)
        file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
        bitmap.recycle()
        return PrivateStagePhoto(file, file.length())
    }

    private fun show(content: @Composable () -> Unit) {
        compose.runOnIdle { org.robolectric.RuntimeEnvironment.setFontScale(2f) }
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f), LocalSonareReveal provides false) {
                GermanC1Theme(content = content)
            }
        }
    }

    private fun snap(name: String) {
        val out = System.getProperty("sonare.host.privatePhotoFrames")?.let(::File) ?: return
        check(out.isDirectory || out.mkdirs())
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(frame))
            File(out, "$name.png").outputStream().use { check(frame.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            frame.recycle()
        }
    }
}
