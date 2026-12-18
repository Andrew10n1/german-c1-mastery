package com.example.ui.ds

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Immersive design system (4 Dec 2026, Instinct; UNCOMPILED at app level until CI). Andrew asked for a
 * bolder, premium look after the gradient-header pass was rejected: full-bleed skill backdrop with glows,
 * glass tiles, segmented progress, pressed-state scale, big type, bottom sheet for info, confetti on good
 * results. Colours may be new hues (no gold, amber, orange). No mascot, no outline buttons, no cards in cards.
 */
object Immersive {
    val Base = SonareColor.Canvas
    val Ink = Color(0xFF0B1020)
    val Sheet = Color(0xFF151A33)
    val Good = SonareColor.Success
    val GoodDeep = Color(0xFF0E8F68)
    val Bad = SonareColor.Error
    val Glass = Color.White.copy(alpha = 0.10f)
    // Sonare reference spec 5 Dec 2026 (worker 4, UNCOMPILED): one violet accent, flat navy surfaces.
    // 7 Dec 2026 (Sonare tokens v1): the five values below alias SonareTokens.kt (identical values, no visual change).
    val Violet = SonareColor.Accent
    val OnViolet = SonareColor.OnAccent
    val Surface1 = SonareColor.Surface1
    val Surface2 = SonareColor.Surface2
    val Hairline = SonareColor.Hairline
}

/** Tap target that shrinks a little while pressed. */
fun Modifier.pressScale(onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.96f else 1f, label = "press")
    this.graphicsLayer { scaleX = sc; scaleY = sc }.clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
}

/**
 * Marks a title as a heading so TalkBack heading navigation can jump between screen and section titles.
 * Apply to the `Text` that names a screen or a sheet; it adds no visual change.
 */
fun Modifier.screenHeading(): Modifier = this.semantics { heading() }

/** Optional local scene window. Only this noninteractive art slot can change, never the content or chrome. */
val LocalEditorialWorldBackdropSlot = staticCompositionLocalOf<(@Composable (Modifier, Color) -> Unit)?> { null }

/** Full-bleed skill backdrop: deep gradient, two big glows, soft bottom decor. Content goes inside. */
@Composable
fun ImmersiveBackdrop(accent: SkillAccent, modifier: Modifier = Modifier, decor: HeroDecor = HeroDecor.Waves, content: @Composable () -> Unit) {
    val world = SonareRooms.forAccent(accent)
    Box(modifier.fillMaxSize().background(Immersive.Base)) {
        Canvas(Modifier.fillMaxSize()) {
            if (world != null) {
                // Room colour world (owner decision 12 Dec 2026): the room's deep tint rises from the top,
                // one wide light field in its glow colour, and the signature rule in its ink. The lower
                // half returns to the canvas so text and tasks keep the shared contrast.
                drawRect(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        0f to world.deep, 0.45f to world.deep.copy(alpha = 0.55f), 0.8f to Immersive.Base
                    )
                )
                drawRect(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(world.glow.copy(alpha = 0.38f), Color.Transparent),
                        center = Offset(size.width * 0.82f, size.height * 0.06f),
                        radius = size.width * 0.95f
                    )
                )
                drawRect(world.ink.copy(alpha = 0.85f), Offset.Zero, Size(size.width, 2.dp.toPx()))
            } else {
                // Spec 1 + 9.6: flat navy, the skill hue only as a 2dp rule at the top edge (no wash, no glows).
                drawRect(accent.bright.copy(alpha = 0.75f), Offset.Zero, Size(size.width, 2.dp.toPx()))
            }
            when (decor) {
                HeroDecor.Waves -> {
                    val n = 28; val gap = size.width / (n + 1)
                    for (i in 1..n) {
                        val h = size.height * (0.03f + 0.10f * kotlin.math.abs(kotlin.math.sin(i * 0.7f)) * (0.55f + 0.45f * kotlin.math.cos(i * 0.23f)))
                        drawRoundRect(Color.White.copy(alpha = 0.04f), Offset(gap * i, size.height * 0.93f - h), Size(gap * 0.42f, h), CornerRadius(gap * 0.2f))
                    }
                }
                // Pages and Dots decor retired (5 Dec 2026, restraint pass): they draw nothing.
                HeroDecor.Pages, HeroDecor.Dots -> Unit
            }
        }
        val window = LocalEditorialWorldBackdropSlot.current
        if (window != null) {
            Box(Modifier.matchParentSize()) {
                window(Modifier.fillMaxWidth().height(238.dp).padding(top = 2.dp), Immersive.Base)
            }
        }
        // One backdrop per viewport. Nested practice panels keep their own deliberate read/record surface.
        if (window == null) content()
        else CompositionLocalProvider(LocalEditorialWorldBackdropSlot provides null, content = content)
    }
}

/** Concentric sound rings around the middle of its box. Put the play disc on top. */
@Composable
fun SoundRings(accent: SkillAccent, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension * 0.30f
        drawRoundRect(Color.White.copy(alpha = 0.16f), Offset(c.x - r, c.y - r), Size(r * 2, r * 2), CornerRadius(r * 0.3f), style = Stroke(width = 1.dp.toPx()))
    }
}

/** Play control: 56 dp flat violet button, radius 12, dark glyph (spec 4 and 9.9). No disc, no glow. */
@Composable
fun GlowDisc(icon: ImageVector, accent: SkillAccent, onClick: () -> Unit, tag: String, size: Int = 132, description: String = "Abspielen") {
    Box(
        Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
            .background(Immersive.Violet)
            .pressScale(onClick).testTag(tag),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = description, tint = Immersive.OnViolet, modifier = Modifier.size(24.dp)) }
}

/** Top row: glass back button, step label, glass info button, and a segmented progress bar. */
@Composable
fun ImmersiveTopBar(label: String, current: Int, total: Int, onBack: () -> Unit, tag: String, onInfo: (() -> Unit)? = null, infoTag: String? = null, accent: SkillAccent = SkillAccent.Hoeren, showProgress: Boolean = true) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(Immersive.Surface2).pressScale(onBack).testTag("${tag}_back"), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück", tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Text(label, style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 15.sp), color = Color.White.copy(alpha = 0.85f), modifier = Modifier.weight(1f).screenHeading().testTag("${tag}_step"))
            if (onInfo != null) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(Immersive.Surface2).pressScale(onInfo).testTag(infoTag ?: "${tag}_info_btn"), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Info, contentDescription = "Info", tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }
        if (showProgress) {
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().testTag("${tag}_progress"), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 0 until total.coerceAtLeast(1)) {
                    val on by animateFloatAsState(if (i < current) 1f else 0f, label = "seg")
                    Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.10f))) {
                        Box(Modifier.fillMaxWidth(on).fillMaxHeight().background(Immersive.Violet))
                    }
                }
            }
        }
    }
}

enum class GlassState { Idle, Selected, Right, Wrong, Dim }

/** Big glass answer tile with a letter chip. Selected = white, right = green, wrong = rose. */
@Composable
fun GlassTile(letter: String, text: String, state: GlassState, accent: SkillAccent, onClick: () -> Unit, tag: String, modifier: Modifier = Modifier) {
    // Spec 1, 3, 6: flat rows, radius 12, selected = violet 16% wash; right/wrong stay semantic and flat.
    val bg: Color = when (state) {
        GlassState.Selected -> Immersive.Violet.copy(alpha = 0.16f)
        GlassState.Right -> Immersive.GoodDeep
        GlassState.Wrong -> Immersive.Bad.copy(alpha = 0.45f)
        else -> Immersive.Surface1
    }
    val ink = Color.White
    val a = if (state == GlassState.Dim) 0.5f else 1f
    Row(
        modifier.fillMaxWidth().testTag(tag).clip(RoundedCornerShape(12.dp)).background(bg).pressScale(onClick)
            .heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(if (state == GlassState.Selected) Immersive.Violet else Immersive.Surface2), contentAlignment = Alignment.Center) {
            Text(letter.uppercase(), style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp, fontWeight = FontWeight.Bold), color = if (state == GlassState.Selected) Immersive.OnViolet else ink.copy(alpha = a))
        }
        Spacer(Modifier.width(14.dp))
        Text(text, style = ExamBodyStyle, color = ink.copy(alpha = a), modifier = Modifier.weight(1f))
        when (state) {
            GlassState.Right -> Icon(Icons.Rounded.Check, contentDescription = "Richtig", tint = Color.White, modifier = Modifier.size(26.dp))
            GlassState.Wrong -> Icon(Icons.Rounded.Close, contentDescription = "Falsch", tint = Color.White, modifier = Modifier.size(26.dp))
            else -> {}
        }
    }
}

private val ExamBodyStyle = androidx.compose.ui.text.TextStyle(fontFamily = InterDaylightFamily, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 24.sp)

/** Main action: white pill with dark text (primary) or glass pill (secondary). Disabled = dimmed, no tap. */
@Composable
fun ImmersiveButton(text: String, onClick: () -> Unit, tag: String, modifier: Modifier = Modifier, primary: Boolean = true, accent: SkillAccent = SkillAccent.Hoeren, icon: ImageVector? = null, enabled: Boolean = true) {
    AppButton(text, onClick, modifier, if (primary) AppButtonStyle.Primary else AppButtonStyle.Secondary, icon = icon, enabled = enabled, tag = tag)
}

/** Small glass chip. */
@Composable
fun GlassChip(text: String, modifier: Modifier = Modifier) {
    Text(text, style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 14.sp), color = Color.White.copy(alpha = 0.92f),
        modifier = modifier.clip(RoundedCornerShape(50)).background(Immersive.Surface2).padding(horizontal = 12.dp, vertical = 6.dp))
}

/**
 * Bottom sheet over a scrim. Shown while [visible]; tap the scrim, the close button or press system Back to dismiss.
 * Accessibility (7 Dec 2026): Back closes the sheet instead of popping the screen behind it, the sheet is a
 * named pane (TalkBack announces its title), its title is a heading and the scrim is a labelled "Schließen" button.
 */
@Composable
fun ImmersiveSheet(visible: Boolean, title: String, onClose: () -> Unit, tag: String, content: @Composable () -> Unit) {
    if (!visible) return
    BackHandler(enabled = true) { onClose() }
    Box(Modifier.fillMaxSize().semantics { paneTitle = title; isTraversalGroup = true }) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.60f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Schließen", role = Role.Button, onClick = onClose)
                .semantics { contentDescription = "Schließen" }
                .testTag("${tag}_scrim")
        )
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().testTag(tag).clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(Immersive.Surface2).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 12.dp, bottom = 28.dp)
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).width(44.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.25f)))
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = daylightSerif(22.sp, lineHeightEm = 1.27f), color = Color.White, modifier = Modifier.weight(1f).screenHeading().testTag("${tag}_title"))
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(Immersive.Hairline).pressScale(onClose).testTag("${tag}_close"), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, contentDescription = "Schließen", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

/** Light body line for sheets. */
@Composable
fun SheetLine(text: String, tag: String) {
    Text(text, style = ExamBodyStyle.copy(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal), color = Color.White.copy(alpha = 0.8f), modifier = Modifier.padding(bottom = 10.dp).testTag(tag))
}

/** Score ring with the number in the middle. */
@Composable
fun BigScore(right: Int, total: Int, accent: SkillAccent, tag: String, modifier: Modifier = Modifier, diameter: Int = 220) {
    val f by animateFloatAsState(if (total == 0) 0f else right.toFloat() / total, label = "score")
    Box(modifier.size(diameter.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(diameter.dp)) {
            val w = 18.dp.toPx(); val tl = Offset(w / 2, w / 2); val sz = Size(size.width - w, size.height - w)
            drawArc(Color.White.copy(alpha = 0.12f), -90f, 360f, false, tl, sz, style = Stroke(w))
            if (f > 0f) drawArc(Brush.sweepGradient(listOf(accent.glow, Color.White, accent.glow)), -90f, 360f * f, false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$right", style = daylightSerif(88.sp).copy(lineHeight = 90.sp), color = Color.White, modifier = Modifier.testTag(tag))
            Text("von $total", style = DaylightLabel.copy(letterSpacing = 0.sp, fontSize = 17.sp), color = Color.White.copy(alpha = 0.8f))
        }
    }
}

/** Static confetti burst in the upper part of the screen (seeded, so renders are stable). */
@Composable
fun ConfettiLayer(accent: SkillAccent, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val rnd = java.util.Random(11L)
        val cols = listOf(accent.glow, Color.White, accent.bright, Immersive.Good, Color(0xFFFF6FA5), Color(0xFF7FD6FF))
        for (i in 0 until 54) {
            val x = rnd.nextFloat() * size.width
            val y = rnd.nextFloat() * size.height * 0.55f
            val w = (6 + rnd.nextInt(8)).dp.toPx(); val h = (10 + rnd.nextInt(10)).dp.toPx()
            rotate(rnd.nextFloat() * 180f, Offset(x, y)) { drawRoundRect(cols[i % cols.size].copy(alpha = 0.85f), Offset(x, y), Size(w, h), CornerRadius(2.dp.toPx())) }
        }
    }
}

enum class SceneKind { Hoeren, Schreiben, Lesen, Sprechen, Pruefung, Kompass, Ki }

/** Custom vector scene per skill, drawn on a canvas (no images). Layered flat shapes with soft glow. */
@Composable
fun SkillScene(kind: SceneKind, accent: SkillAccent, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val c = Offset(w / 2, h / 2)
        // 5 Dec 2026 (spec section 8): no glow orb or disc behind the scene. Flat, the glyph stands on the screen.
        val white = Color.White; val soft = Color.White.copy(alpha = 0.55f)
        when (kind) {
            SceneKind.Hoeren -> {
                val r = h * 0.30f
                drawArc(white, 180f, 180f, false, Offset(c.x - r, c.y - r * 1.15f), Size(r * 2, r * 2), style = Stroke(h * 0.07f, cap = StrokeCap.Round))
                drawRoundRect(white, Offset(c.x - r - h * 0.06f, c.y - r * 0.12f), Size(h * 0.15f, h * 0.30f), CornerRadius(h * 0.07f))
                drawRoundRect(white, Offset(c.x + r - h * 0.09f, c.y - r * 0.12f), Size(h * 0.15f, h * 0.30f), CornerRadius(h * 0.07f))
                for (i in 1..3) { drawArc(soft, -35f, 70f, false, Offset(c.x + r + h * 0.04f, c.y - h * 0.03f - i * h * 0.05f), Size(i * h * 0.10f, i * h * 0.10f), style = Stroke(h * 0.022f, cap = StrokeCap.Round)) }
            }
            SceneKind.Schreiben -> {
                val pw = h * 0.50f; val ph = h * 0.62f
                rotate(-8f, c) {
                    drawRoundRect(white, Offset(c.x - pw / 2, c.y - ph / 2), Size(pw, ph), CornerRadius(h * 0.05f))
                    for (i in 0..4) drawRoundRect(accent.deep.copy(alpha = 0.35f), Offset(c.x - pw * 0.36f, c.y - ph * 0.30f + i * ph * 0.14f), Size(pw * (if (i == 4) 0.4f else 0.72f), h * 0.022f), CornerRadius(h * 0.01f))
                    for (i in 0..4) drawCircle(accent.deep, h * 0.018f, Offset(c.x - pw / 2, c.y - ph * 0.36f + i * ph * 0.18f))
                }
                rotate(38f, Offset(c.x + pw * 0.45f, c.y + ph * 0.15f)) {
                    drawRoundRect(accent.glow, Offset(c.x + pw * 0.40f, c.y - ph * 0.30f), Size(h * 0.075f, h * 0.52f), CornerRadius(h * 0.035f))
                    drawRoundRect(white, Offset(c.x + pw * 0.40f, c.y + ph * 0.18f), Size(h * 0.075f, h * 0.07f), CornerRadius(h * 0.02f))
                }
            }
            SceneKind.Lesen -> {
                val bw = h * 0.46f; val bh = h * 0.56f
                val left = androidx.compose.ui.graphics.Path().apply {
                    moveTo(c.x, c.y - bh / 2); lineTo(c.x - bw, c.y - bh / 2 + h * 0.06f); lineTo(c.x - bw, c.y + bh / 2); lineTo(c.x, c.y + bh / 2 - h * 0.06f); close()
                }
                val right = androidx.compose.ui.graphics.Path().apply {
                    moveTo(c.x, c.y - bh / 2); lineTo(c.x + bw, c.y - bh / 2 + h * 0.06f); lineTo(c.x + bw, c.y + bh / 2); lineTo(c.x, c.y + bh / 2 - h * 0.06f); close()
                }
                drawPath(left, white.copy(alpha = 0.92f)); drawPath(right, white)
                for (i in 0..3) {
                    drawRoundRect(accent.deep.copy(alpha = 0.30f), Offset(c.x - bw * 0.85f, c.y - bh * 0.28f + i * bh * 0.17f), Size(bw * 0.68f, h * 0.02f), CornerRadius(h * 0.01f))
                    drawRoundRect(accent.deep.copy(alpha = 0.30f), Offset(c.x + bw * 0.17f, c.y - bh * 0.28f + i * bh * 0.17f), Size(bw * 0.68f, h * 0.02f), CornerRadius(h * 0.01f))
                }
                drawRoundRect(accent.glow, Offset(c.x + bw * 0.55f, c.y - bh / 2 + h * 0.05f), Size(h * 0.05f, h * 0.16f), CornerRadius(h * 0.012f))
            }
            SceneKind.Sprechen -> {
                val mw = h * 0.22f; val mh = h * 0.40f
                drawRoundRect(white, Offset(c.x - mw / 2, c.y - mh * 0.75f), Size(mw, mh), CornerRadius(mw / 2))
                drawArc(white, 0f, 180f, false, Offset(c.x - mw * 0.85f, c.y - mh * 0.78f), Size(mw * 1.7f, mh * 1.1f), style = Stroke(h * 0.035f, cap = StrokeCap.Round))
                drawRoundRect(white, Offset(c.x - h * 0.017f, c.y + mh * 0.30f), Size(h * 0.034f, h * 0.12f), CornerRadius(h * 0.01f))
                drawRoundRect(white, Offset(c.x - h * 0.10f, c.y + mh * 0.30f + h * 0.11f), Size(h * 0.20f, h * 0.03f), CornerRadius(h * 0.015f))
                drawRoundRect(soft, Offset(c.x + h * 0.20f, c.y - h * 0.32f), Size(h * 0.30f, h * 0.18f), CornerRadius(h * 0.07f))
                drawRoundRect(accent.glow.copy(alpha = 0.7f), Offset(c.x - h * 0.50f, c.y - h * 0.10f), Size(h * 0.20f, h * 0.13f), CornerRadius(h * 0.06f))
            }
            // 4 Dec 2026 (redesign worker 1): scenes for the exam/practice group.
            SceneKind.Pruefung -> {
                // A tick on a flat rounded square: no target rings (spec section 8).
                drawRoundRect(white.copy(alpha = 0.55f), Offset(c.x - h * 0.30f, c.y - h * 0.30f), Size(h * 0.60f, h * 0.60f), CornerRadius(h * 0.10f), style = Stroke(h * 0.028f))
                val tick = androidx.compose.ui.graphics.Path().apply {
                    moveTo(c.x - h * 0.17f, c.y + h * 0.005f)
                    lineTo(c.x - h * 0.045f, c.y + h * 0.125f)
                    lineTo(c.x + h * 0.21f, c.y - h * 0.15f)
                }
                drawPath(tick, accent.glow, style = Stroke(h * 0.055f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            }
            SceneKind.Kompass -> {
                // Compass: the placement shows where you start, not a grade.
                drawRoundRect(white, Offset(c.x - h * 0.34f, c.y - h * 0.34f), Size(h * 0.68f, h * 0.68f), CornerRadius(h * 0.10f), style = Stroke(h * 0.028f))
                for (k in 0..3) rotate(k * 90f, c) {
                    drawRoundRect(soft, Offset(c.x - h * 0.012f, c.y - h * 0.42f), Size(h * 0.024f, h * 0.075f), CornerRadius(h * 0.012f))
                }
                val needle = androidx.compose.ui.graphics.Path().apply {
                    moveTo(c.x, c.y - h * 0.26f); lineTo(c.x + h * 0.065f, c.y + h * 0.02f); lineTo(c.x, c.y + h * 0.10f); lineTo(c.x - h * 0.065f, c.y + h * 0.02f); close()
                }
                rotate(38f, c) { drawPath(needle, accent.glow) }
                drawRoundRect(white, Offset(c.x - h * 0.03f, c.y - h * 0.03f), Size(h * 0.06f, h * 0.06f), CornerRadius(h * 0.012f))
            }
            SceneKind.Ki -> {
                // Spark network: the coach connects your errors.
                val rr = h * 0.34f
                val pts = (0 until 6).map { i ->
                    val a = Math.toRadians((i * 60 - 90).toDouble())
                    Offset(c.x + (rr * kotlin.math.cos(a)).toFloat(), c.y + (rr * kotlin.math.sin(a)).toFloat())
                }
                pts.forEach { p -> drawLine(soft.copy(alpha = 0.4f), c, p, h * 0.016f) }
                drawRoundRect(accent.glow.copy(alpha = 0.45f), Offset(c.x - h * 0.15f, c.y - h * 0.15f), Size(h * 0.30f, h * 0.30f), CornerRadius(h * 0.04f))
                drawRoundRect(white, Offset(c.x - h * 0.08f, c.y - h * 0.08f), Size(h * 0.16f, h * 0.16f), CornerRadius(h * 0.025f))
                pts.forEachIndexed { i, p -> drawRoundRect(if (i % 2 == 0) accent.glow else white.copy(alpha = 0.85f), Offset(p.x - h * 0.035f, p.y - h * 0.035f), Size(h * 0.07f, h * 0.07f), CornerRadius(h * 0.012f)) }
            }
        }
    }
}
