package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

/**
 * Photo hero for reading/library surfaces — the replacement for the
 * deterministic generated scene ([GeneratedSceneCanvas]).
 *
 * Rule (29 Nov 2026, lane 7 — onboarding / placeholder artwork):
 * a surface shows a real, licensed photograph, or it shows no picture
 * at all. The abstract Canvas-drawn silhouette scene was a stand-in:
 * it looked like art but taught nothing and photographed nothing, and
 * it rendered exactly where a real image belonged (the no-photo
 * fallback in ReadingLibraryScreen). It is not kept as a decorative
 * fallback.
 *
 * Behaviour:
 * - [ScenePhotoResolver.photoFor] returns a licensed photo for this
 *   content id -> the photo renders at the same 120dp footprint the
 *   generated scene used, with its credit line travelling with it
 *   (DomainHeroes.kt rule: a photo never renders without its credit).
 * - No licensed photo yet -> a single 1dp amber rule and nothing else.
 *   No fake art, no grey "missing image" box, no user-facing
 *   "Kein Bild" text. Visual silence is the honest fallback, the same
 *   treatment the visual-first pass (6721e415) gave the Heute cover
 *   when no lesson imagery existed.
 *
 * The photo map starts EMPTY on purpose. Lane 5 (photo licences) fills
 * [LICENSED_SCENE_PHOTOS] with licensed assets only, one entry per
 * content id, each with its source URL / photographer / licence
 * recorded in app/src/main/res/raw/credits.md first. Do NOT add a
 * drawable here from memory, from an unverified Pixabay username
 * string, or from a hotlink. An entry without a credits.md record is
 * a licence violation waiting to happen, not a photo.
 *
 * NOT verified: no compile, no test run, no CI, no device in this lane
 * (no JDK/SDK in this workspace). The call-site swap
 * (ReadingLibraryScreen.kt:392 and :508) is staged separately as an
 * edit spec; [GeneratedSceneCanvas] /
 * [com.example.domain.engine.GeneratedSceneEngine] are deleted in the
 * same push as the swap, once a repo-wide search confirms zero
 * remaining references.
 */

data class ScenePhoto(
    val resId: Int,
    val credit: String
)

/**
 * Licensed scene photos, keyed by content id (passage id).
 * EMPTY until lane 5 supplies verified licensed assets.
 * Asset path convention for lane 5: res/drawable-nodpi/scene_<id>.jpg
 * (bundled, licensed, credited) — or reuse of an already-licensed
 * hero via its existing drawable. Never a remote URL: scene heroes
 * must render offline.
 */
val LICENSED_SCENE_PHOTOS: Map<String, ScenePhoto> = emptyMap()

object ScenePhotoResolver {
    fun photoFor(contentId: String): ScenePhoto? = LICENSED_SCENE_PHOTOS[contentId]
}

@Composable
fun ScenePhotoHero(
    contentId: String,
    accent: Color,
    ground: Color,
    modifier: Modifier = Modifier
) {
    val photo = ScenePhotoResolver.photoFor(contentId)
    if (photo != null) {
        Column(modifier = modifier) {
            Image(
                painter = painterResource(photo.resId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = photo.credit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        // No licensed photo for this content: visual silence.
        // A 1dp amber rule marks the hero slot without faking imagery.
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(accent.copy(alpha = 0.35f))
        )
    }
}
