package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.uicomponents.R
import com.example.ui.ds.DsShape
import com.example.ui.theme.DsArticleTitle

/**
 * Shared domain-hero photography (the eight Pixabay images that ship in
 * drawable-nodpi). One map, one credit line per image, used by every screen
 * that wants a full-bleed topic photograph: the reading library, the Explore
 * cards and the daily cover. The credit is mandatory wherever the image is
 * rendered, so it travels with the hero.
 *
 * Second set (29 Nov 2026, photo-licences lane): [SECONDARY_HEROES] — the
 * seven bundled `chapter_stage0–6` AI-generated illustrations, credited
 * `Illustration: KI-generiert`. The two pools are deliberately separate:
 * photo credits and illustration credits must never mix, and
 * [DOMAIN_HERO_LIST] stays exactly the eight photos (pinned by
 * `DomainHeroRotationTest`). No call site is wired to the second set yet —
 * wiring it into a cover is a UI decision for the owning lane; the pool,
 * the rotation ([secondaryHero]) and the credit are ready. See
 * `app/src/main/res/raw/credits.md` §9 for the licence record.
 */
data class DomainHero(val resId: Int, val credit: String)

val DOMAIN_HEROES: Map<String, DomainHero> = mapOf(
    "ACADEMIC_RESEARCH" to DomainHero(R.drawable.img_reader_hero_academic, "Foto: Falkenpost · Pixabay"),
    "LEGAL_ADMINISTRATIVE" to DomainHero(R.drawable.img_reader_hero_legal, "Foto: Tama66 · Pixabay"),
    "BUSINESS_CORPORATE" to DomainHero(R.drawable.img_reader_hero_business, "Foto: mwitt1337 · Pixabay"),
    "POLITICS_SOCIETY" to DomainHero(R.drawable.img_reader_hero_politics, "Foto: Kookay · Pixabay"),
    "CULTURE_ARTS" to DomainHero(R.drawable.img_reader_hero_culture, "Foto: onkelglocke · Pixabay"),
    "SCIENCE_TECHNOLOGY" to DomainHero(R.drawable.img_reader_hero_science, "Foto: luvqs · Pixabay"),
    "PSYCHOLOGY_SOCIETY" to DomainHero(R.drawable.img_reader_hero_psychology, "Foto: JESHOOTS-com · Pixabay"),
    "ENVIRONMENT_URBAN" to DomainHero(R.drawable.img_reader_hero_environment, "Foto: Pexels · Pixabay")
)

fun domainHero(domain: String?): DomainHero? = domain?.let { DOMAIN_HEROES[it] }

/** The eight heroes in their declared order — the rotation pool. `mapOf` preserves it. */
val DOMAIN_HERO_LIST: List<DomainHero> = DOMAIN_HEROES.values.toList()

/**
 * Deterministic rotation over the eight credited heroes, keyed by [contextKey]
 * (a unit/topic/passage/resource id). `String.hashCode()` is specified by the JDK,
 * so the same key always picks the same photo on every device and run.
 *
 * Trade-off, stated plainly: the rotated photo no longer encodes the domain — a
 * politics topic can show the science photo. That is the point of this rotation
 * (the same eight photos must not render identically in every context), and the
 * attribution stays correct because the credit travels with the hero
 * (`DomainHero.credit` is rendered wherever the photo is). A blank key keeps the
 * old behaviour: the exact domain hero.
 */
fun variedHero(contextKey: String): DomainHero? {
    if (contextKey.isBlank() || DOMAIN_HERO_LIST.isEmpty()) return null
    val index = ((contextKey.hashCode() % DOMAIN_HERO_LIST.size) + DOMAIN_HERO_LIST.size) % DOMAIN_HERO_LIST.size
    return DOMAIN_HERO_LIST[index]
}

/** Domain lookup with per-context rotation; blank key falls back to [domainHero]. */
fun variedDomainHero(domain: String?, contextKey: String): DomainHero? =
    if (contextKey.isBlank()) domainHero(domain) else variedHero("$domain|$contextKey")

/** Pillar lookup with per-context rotation; blank key falls back to [pillarHero]. */
fun variedPillarHero(pillar: com.example.domain.model.C1Pillar?, contextKey: String): DomainHero? =
    if (contextKey.isBlank()) pillarHero(pillar) else variedHero("$pillar|$contextKey")

/**
 * Second hero set: the seven bundled `chapter_stage0–6` illustrations.
 *
 * Provenance (see `credits.md` §4/§9): AI-generated illustrations produced
 * for this app — no third-party photograph, no photographer to credit, no
 * stock licence to clear. They already render in-app as stage key art
 * (`SceneStage.sceneKeyArtCredit`) and as the Roadmap stage header, always
 * with the credit `Illustration: KI-generiert`; that same credit travels
 * with each hero here. The 46 `unit_*` covers are NOT in this pool: each
 * belongs to one unit, so they are not generic covers. The two governing
 * art-direction reference screenshots (`docs/design/assets/`, Dweller /
 * National Geographic) are NOT in this pool either: the governing doc
 * forbids shipping them as assets.
 *
 * The scene names in the comments are the `SceneStage` mappings for each
 * plate, i.e. what each illustration was drawn to stand for — not a visual
 * inspection of the file.
 */
val AI_ILLUSTRATION_CREDIT = "Illustration: KI-generiert"

val SECONDARY_HEROES: List<DomainHero> = listOf(
    DomainHero(R.drawable.chapter_stage0, AI_ILLUSTRATION_CREDIT), // Steering committee / ethics board
    DomainHero(R.drawable.chapter_stage1, AI_ILLUSTRATION_CREDIT), // Transformation workshop
    DomainHero(R.drawable.chapter_stage2, AI_ILLUSTRATION_CREDIT), // Press club
    DomainHero(R.drawable.chapter_stage3, AI_ILLUSTRATION_CREDIT), // Academic podium
    DomainHero(R.drawable.chapter_stage4, AI_ILLUSTRATION_CREDIT), // Consultation room
    DomainHero(R.drawable.chapter_stage5, AI_ILLUSTRATION_CREDIT), // Admin document flow
    DomainHero(R.drawable.chapter_stage6, AI_ILLUSTRATION_CREDIT) // Literaturhaus
)

/** The seven second-set heroes in their declared order — the rotation pool. */
val SECONDARY_HERO_LIST: List<DomainHero> = SECONDARY_HEROES

/**
 * Deterministic rotation over the seven second-set illustrations, keyed by
 * [contextKey] — the same `String.hashCode()` scheme as [variedHero], so the
 * same key always picks the same illustration on every device and run.
 * Kept separate from [variedHero] on purpose: the two pools carry different
 * kinds of credit, and callers choose photo vs illustration explicitly.
 * A blank key returns null (no exact-illustration fallback exists, unlike
 * the domain/pillar lookups above).
 */
fun secondaryHero(contextKey: String): DomainHero? {
    if (contextKey.isBlank() || SECONDARY_HERO_LIST.isEmpty()) return null
    val index = ((contextKey.hashCode() % SECONDARY_HERO_LIST.size) + SECONDARY_HERO_LIST.size) % SECONDARY_HERO_LIST.size
    return SECONDARY_HERO_LIST[index]
}


/** Learning pillar → the photograph that stands for that kind of work.
 *  The Heute cover no longer renders a photo (typographic cover since the
 *  visual-first pass, 29 Nov 2026 — `TodayJourney.kt`); this is the
 *  blank-key fallback for [variedPillarHero]. */
fun pillarHero(pillar: com.example.domain.model.C1Pillar?): DomainHero? = when (pillar) {
    com.example.domain.model.C1Pillar.NOMINALISIERUNG -> DOMAIN_HEROES["ACADEMIC_RESEARCH"]
    com.example.domain.model.C1Pillar.KONJUNKTIV -> DOMAIN_HEROES["POLITICS_SOCIETY"]
    com.example.domain.model.C1Pillar.SATZGEFUEGE -> DOMAIN_HEROES["BUSINESS_CORPORATE"]
    com.example.domain.model.C1Pillar.NOMEN_VERB,
    // D7 (29 Nov 2026): the collocation patterns share NOMEN_VERB's hero — same kind of work.
    com.example.domain.model.C1Pillar.ADJEKTIV_NOMEN,
    com.example.domain.model.C1Pillar.VERB_ADVERB -> DOMAIN_HEROES["LEGAL_ADMINISTRATIVE"]
    com.example.domain.model.C1Pillar.MODALPARTIKELN -> DOMAIN_HEROES["PSYCHOLOGY_SOCIETY"]
    // RHETORIK → CULTURE_ARTS (29 Nov 2026, photo-licences lane): the old
    // mapping was SCIENCE_TECHNOLOGY, and the user saw that laboratory
    // stock photo over rhetoric content on device. Best fit within the
    // existing eight: rhetoric is performed public speech, and this keeps
    // every pillar on a distinct hero. Stated honestly: no one on this lane
    // visually inspected the eight photos, so this is a domain-fit choice,
    // not a verified picture-content match — the true fix is a rhetoric
    // photograph in the owner-sourced second photo set (see credits.md §9).
    com.example.domain.model.C1Pillar.RHETORIK -> DOMAIN_HEROES["CULTURE_ARTS"]
    null -> null
}

/**
 * The credit line for any photograph in the product: one component, quiet by
 * default, readable on bright photos and on card surfaces alike.
 */
@Composable
fun ImageCredit(
    credit: String,
    modifier: Modifier = Modifier,
    onPhoto: Boolean = true,
    compact: Boolean = false
) {
    val palette = com.example.ui.theme.LocalVibePalette.current
    Text(
        text = credit,
        style = MaterialTheme.typography.labelSmall.copy(
            // No type token (28 Nov 2026): 8.sp compact credit is a single use, below labelSmall (10.5.sp).
            fontSize = if (compact) 8.sp else MaterialTheme.typography.labelSmall.fontSize
        ),
        color = if (onPhoto) Color.White.copy(alpha = 0.92f) else palette.textSecondary,
        maxLines = if (compact) 1 else 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .background(
                color = if (onPhoto) Color.Black.copy(alpha = 0.60f) else Color.Transparent,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(palette.visualStyle.miniRadiusDp.dp)
            )
            .padding(horizontal = if (compact) 4.dp else 6.dp, vertical = if (compact) 2.dp else 3.dp)
    )
}

/**
 * Compact photograph for tile grids: the image, a light bottom scrim and the
 * mandatory credit. Description is required so TalkBack never meets a bare image.
 */
@Composable
fun DsPhotoThumb(
    hero: DomainHero,
    contentDescription: String,
    modifier: Modifier = Modifier,
    height: Dp = 96.dp,
    // No token (28 Nov 2026): default equals tileRadiusDp (10.dp) but a Dp parameter default cannot read the palette.
    corner: Dp = 10.dp
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(corner))
        ) {
            Image(
                painter = painterResource(hero.resId),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        ImageCredit(
            credit = hero.credit,
            compact = true,
            onPhoto = false
        )
    }
}

/**
 * Full-bleed hero photograph with the editorial headline set over a bottom
 * scrim, and the mandatory credit as a quiet badge. The photograph is the
 * focal point; the scrim is only as tall as the text needs.
 */
@Composable
fun DomainHeroBand(
    hero: DomainHero,
    title: String,
    modifier: Modifier = Modifier,
    height: Dp = 190.dp,
    badge: String? = null,
    contentDescription: String = title,
    action: (@Composable () -> Unit)? = null
) {
    Box(modifier = modifier.fillMaxWidth().height(height)) {
        Image(
            painter = painterResource(hero.resId),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Scrim: strong where the title sits (effective black alpha >= 0.52 across
        // the title zone, vs 0.42 needed for 3:1 on a bright photo); the top of the
        // photo stays bright.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 0.9f }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.38f),
                            0.15f to Color.Black.copy(alpha = 0.48f),
                            0.45f to Color.Black.copy(alpha = 0.58f),
                            1f to Color.Black.copy(alpha = 0.88f)
                        )
                    )
                }
        )
        ImageCredit(
            credit = hero.credit,
            compact = true,
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
        )
        if (badge != null) {
            val heroPalette = com.example.ui.theme.LocalVibePalette.current
            Text(
                text = badge.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp
                ),
                color = heroPalette.onPrimaryAccent,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .background(
                        color = heroPalette.primaryAccent,
                        shape = DsShape.pill
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = title,
                style = DsArticleTitle.copy(color = Color.White),
                maxLines = if (action != null) 2 else 3,
                overflow = TextOverflow.Ellipsis
            )
            action?.invoke()
        }
    }
}

