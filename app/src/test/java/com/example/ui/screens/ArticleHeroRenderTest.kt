package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.example.data.resource.GermanLearningResource
import com.example.data.resource.GermanResourceFormat
import com.example.data.resource.NativeArticle
import com.example.data.settings.readerDataStore
import com.example.domain.model.C1SkillDomain
import com.example.ui.ArticleReaderUiState
import com.example.ui.SentenceTranslationUiState
import com.example.ui.WordLookupUiState
import com.example.ui.theme.GermanC1Theme
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * The reference article surface opens on an atmospheric full-bleed photograph even
 * when the publisher supplies no image. That fallback only ever had semantics
 * assertions; this renders it so the actual pixels are inspected, and proves the
 * photograph never overflows its column at phone or wide width.
 *
 * The photograph is the app's own credited library and is labelled
 * "APP-GRAFIK · NICHT VOM ANBIETER" — never presented as the source's artwork.
 */
abstract class ArticleHeroRenderBase {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    protected abstract val frameName: String

    @Before
    fun clearReaderPrefs() {
        runBlocking {
            ApplicationProvider.getApplicationContext<Context>()
                .readerDataStore.edit { it.clear() }
        }
    }

    private fun resource() = GermanLearningResource(
        id = "article-hero-render",
        title = "Der Originalartikel",
        sourceName = "Deutschlandfunk",
        url = "https://example.de/ohne-titelbild",
        format = GermanResourceFormat.ARTICLE,
        summaryDe = "Zusammenfassung der Quelle",
        publishedAt = "12.03.2026",
        relatedSkills = emptySet<C1SkillDomain>(),
        accessNoteDe = "Öffentlich verfügbar",
        imageUrl = null,
        imageCreditDe = null
    )

    private fun ready() = ArticleReaderUiState.Ready(
        article = NativeArticle(
            title = "Sprachen lernen im Erwachsenenalter",
            text = "Erwachsene lernen Sprachen anders als Kinder.\n\n" +
                "Zweiter Absatz mit klaren Wörtern und Satzbau.",
            sourceUrl = "https://example.de/ohne-titelbild",
            imageUrl = null
        ),
        resource = resource()
    )

    protected fun renderArticle() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            GermanC1Theme {
                Box(Modifier.fillMaxSize().background(LocalVibePalette.current.canvasBg)) {
                    ArticleReaderOverlay(
                        state = ready(),
                        wordLookupState = WordLookupUiState.Idle,
                        onWordTapped = { _, _, _, _ -> },
                        onSaveTappedWord = {},
                        onDismissWordSheet = {},
                        sentenceTranslationState = SentenceTranslationUiState.Hidden,
                        onTranslateSentence = {},
                        onSpeakWord = {},
                        onClose = {},
                        onOpenOriginal = {},
                        onRetry = null
                    )
                }
            }
        }
        repeat(4) {
            compose.mainClock.advanceTimeBy(400)
            compose.waitForIdle()
        }

        compose.onNodeWithTag("article_atmospheric_hero").assertExists()
        compose.onNodeWithText("APP-GRAFIK · NICHT VOM ANBIETER").assertExists()
        compose.onNodeWithTag("article_hero").assertDoesNotExist()

        val widthDp = compose.activity.resources.configuration.screenWidthDp.toFloat()
        val hero = compose.onNodeWithTag("article_atmospheric_hero").getUnclippedBoundsInRoot()
        assertTrue("hero overflows $hero in ${widthDp}dp", hero.left.value >= 0f && hero.right.value <= widthDp)
        // Full-bleed: the photograph runs edge to edge, not as an inset card.
        assertTrue(
            "hero is inset: $hero in ${widthDp}dp",
            hero.left.value <= 1f && hero.right.value >= widthDp - 1f
        )
        // It has to carry the first screen, like the reference's cover.
        val heroHeight = hero.bottom.value - hero.top.value
        assertTrue("hero is only $heroHeight tall in ${widthDp}dp", heroHeight >= 300f)
        // The headline is set into the photograph, and the masthead never repeats it.
        val headline = compose.onNodeWithText("Sprachen lernen im Erwachsenenalter")
            .getUnclippedBoundsInRoot()
        assertTrue(
            "headline $headline is not on the hero $hero",
            headline.top.value >= hero.top.value && headline.bottom.value <= hero.bottom.value
        )
        compose.onAllNodesWithText("Sprachen lernen im Erwachsenenalter").assertCountEquals(1)

        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(
            view.width.coerceAtLeast(1), view.height.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "$frameName.png")).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun articleWithoutSourceImageStillOpensOnPhotography() = renderArticle()
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ArticleHeroPhoneRenderTest : ArticleHeroRenderBase() {
    override val frameName = "article_hero_390"
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w1280dp-h800dp-xhdpi")
class ArticleHeroDesktopRenderTest : ArticleHeroRenderBase() {
    override val frameName = "article_hero_1280"
}

