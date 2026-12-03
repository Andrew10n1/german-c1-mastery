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
import com.example.uicomponents.R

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
 * The photo map started EMPTY on purpose (lane 7). Lane 5 (photo
 * licences) filled it on 29 Nov 2026 with the three verified licensed
 * assets only — one entry per content id, each with its source URL /
 * photographer / licence recorded in app/src/main/res/raw/credits.md
 * §1 first. Do NOT add a drawable here from memory, from an unverified
 * Pixabay username string, or from a hotlink. An entry without a
 * credits.md record is a licence violation waiting to happen, not a
 * photo. The other 16 bundled images stay out: 5 heroes, 3 topic photos
 * and the §3 set are still UNVERIFIED (see credits.md §1–§3).
 *
 * Reachability (29 Nov 2026, photo-licences lane): the two
 * ReadingLibraryScreen call sites used to consult this map only when
 * variedDomainHero returned null — which never happens for a non-blank
 * passage id, so the map was dead code. Both call sites now check
 * ScenePhotoResolver.photoFor(passage.id) FIRST: a verified licensed
 * photo wins over the rotated domain hero (which may be one of the five
 * still-unverified heroes). Passages without a licensed photo keep the
 * old behaviour (rotated domain hero, else the 1dp rule).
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
 * Filled 29 Nov 2026 (photo-licences lane, base HEAD `38fa0dc3`) with the
 * three verified licensed assets only — see credits.md §1 for the source
 * URL / photographer / licence of each. Asset convention: reuse of an
 * already-licensed hero via its existing drawable (no new file staged).
 * Never a remote URL: scene heroes must render offline.
 *
 * - `rp_academic_01` (ACADEMIC_RESEARCH, c1_reading_passages.json):
 *   Falkenpost, Pixabay photo 1629308, CC0.
 * - `rp_culture_05` (CULTURE_ARTS, c1_reading_passages.json):
 *   onkelglocke (Andreas Glöckner), Pixabay photo 4609877, Pixabay free
 *   licence (era unpinned — upload date not established).
 * - `rp_science_06` (SCIENCE_TECHNOLOGY, c1_reading_passages.json):
 *   luvqs, Pixabay photo 2141259, CC0 1.0.
 * These are the only three year-expansion passages in a verified domain
 * (16 passages, 16 distinct domains); unit passages are all GENERAL_C1
 * and map to no verified photo. NOT verified: no compile, no test run,
 * no CI, no device in this lane (no JDK/SDK in this workspace).
 */
val LICENSED_SCENE_PHOTOS: Map<String, ScenePhoto> = mapOf(
    "rp_academic_01" to ScenePhoto(
        R.drawable.img_reader_hero_academic, "Foto: Falkenpost · Pixabay"
    ),
    "rp_culture_05" to ScenePhoto(
        R.drawable.img_reader_hero_culture, "Foto: onkelglocke · Pixabay"
    ),
    "rp_science_06" to ScenePhoto(
        R.drawable.img_reader_hero_science, "Foto: luvqs · Pixabay"
    ),
    // 3 Dec 2026 (lane I): Commons photos from Lane N's chunk 36 (credits.md 1b); CC BY-SA, so the credit renders.
    "rp_legal_02" to ScenePhoto(
        R.drawable.img_reader_hero_legal, "Foto: Florian Koppe · CC BY-SA 3.0"
    ),
    "rp_policy_04" to ScenePhoto(
        R.drawable.img_reader_hero_politics, "Foto: De-okin · CC BY-SA 3.0"
    ),
    "rp_environment_08" to ScenePhoto(
        R.drawable.img_reader_hero_environment, "Foto: Dietmar Rabich · CC BY-SA 4.0"
    )
)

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
                contentDescription = "Szenenfoto zum Lesetext (${photo.credit})",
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
