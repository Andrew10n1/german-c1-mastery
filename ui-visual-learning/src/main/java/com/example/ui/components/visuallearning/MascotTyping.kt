package com.example.ui.components.visuallearning

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DsSpace
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.delay

// Fixed mascot colours — Sonare's own palette (deep ink / cream /
// amber), matching the approved plush artwork (29 Nov 2026,
// files/mascot/media-generation-fux-plush-style-0-429ee1bc-…webp) and
// the looping typing video (files/mascot/sonare-mascot-typing.mp4):
// amber fur with a deeper amber shade for the plush pile, cream
// muzzle and chest, deep-ink headset and nose, dark laptop. The blush
// is a soft warm rose, used only for the cheek dots.
private val MascotAmber = Color(0xFFE8A33D)
private val MascotAmberDeep = Color(0xFFD98E2B)
private val MascotCream = Color(0xFFF5EFE3)
private val MascotInk = Color(0xFF0E1513)
private val MascotLaptop = Color(0xFF26262A)
private val MascotLaptopEdge = Color(0xFF3A3A40)
private val MascotBlush = Color(0xFFEFA08C)

private const val MASCOT_TYPE_DELAY_MS = 90L
private const val MASCOT_TYPE_HOLD_MS = 1400L
private const val MASCOT_TYPE_RESET_MS = 300L

/**
 * Session companion (29 Nov 2026): Fux, the amber fox — Sonare's own
 * iconic mascot, invented for the app. He is a calm, clever mentor — a
 * study partner, not a nagging pet: he works (types, wears a headset
 * and round glasses) while the AI grades, and he never begs, dances,
 * or guilts. He is the companion, never the logo: Sonare's brand is
 * the § mark and the wordmark; the fox guides and celebrates at the
 * edges (greetings, transitions, feedback, empty states, milestones),
 * never mid-task and never as a modal that must be dismissed.
 *
 * Cuter pass (29 Nov 2026, ~13:20 CET): rounder face and body, bigger
 * eyes with a sparkle, small rounded ears, chubbier cheeks with a soft
 * blush, rounder paws — cute, not goofy, not babyish, not Duolingo-like.
 * The blink is a soft closed-eye curve now, not a flat dash.
 *
 * Plush pass (29 Nov 2026, ~14:35 CET): the approved artwork is a soft
 * fluffy 3D-plush render, so the vector fox gets plush pile — a deeper
 * amber shade layered at the tail and the cheek edges, a thicker tail
 * stroke, a clearer §-curl (two stacked loops, instantly readable as
 * the paragraph mark, not a spiral), and slightly bigger eye sparkles.
 * Face, eyes, blush, blink, headset, laptop and all behaviour are
 * unchanged. The plush typing video is still being regenerated — the
 * shipped video is the cuter cut until it lands.
 *
 * Signature detail: his bushy tail curls into a "§" — the Sonare
 * paragraph mark. That curl is his ownable mark. Drawn with vector
 * shapes, no binary asset. The looping typing video
 * (files/mascot/sonare-mascot-typing.mp4) is the same character; this
 * composable is the shippable, asset-free form of him.
 *
 * Behaviour: code characters appear one by one in the terminal bubble
 * beside him (unless [showTerminal] is false — greetings, feedback and
 * empty states show just the fox), then the line holds, clears and
 * retypes. The bob is tied to the keystrokes (he bobs as he types), so
 * there is no second animation system to gate — the blink is tied to
 * the same loop too: his eyes close for the 300 ms reset gap between
 * cycles, about one blink every three seconds. [compact] renders him
 * small (56 dp) for greetings and inline moments; the full size is
 * 96 dp.
 *
 * Reduced motion ([LocalReducedMotion]): he sits still, the eyes stay
 * open and the whole code line shows at once — no loop, no bob, no
 * blink. The composable never animates its own entrance: it is fully
 * legible on frame one.
 *
 * Text: the only string is a code snippet (default `fun main() { }`) —
 * code glyphs, no German UI string is invented.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMascotFigure(eyesOpen: Boolean) {
                val w = size.width
                val h = size.height

                // Bushy tail, curled into a "§" — the Sonare paragraph
                // mark. That curl is his ownable mark: two stacked
                // loops, drawn as one stroked S-curve with a cream tip.
                // Plush pass: a deeper-amber under-stroke gives the pile
                // depth, the stroke is thicker, and the top loop hooks
                // back inward so the curl reads as §, not a spiral.
                // Drawn first, behind the body.
                val tailPath = Path().apply {
                    moveTo(w * 0.20f, h * 0.84f)
                    cubicTo(w * 0.03f, h * 0.83f, w * 0.01f, h * 0.72f, w * 0.09f, h * 0.65f)
                    cubicTo(w * 0.15f, h * 0.60f, w * 0.14f, h * 0.57f, w * 0.08f, h * 0.54f)
                    cubicTo(w * 0.02f, h * 0.51f, w * 0.03f, h * 0.42f, w * 0.10f, h * 0.40f)
                    cubicTo(w * 0.15f, h * 0.38f, w * 0.14f, h * 0.34f, w * 0.09f, h * 0.33f)
                }
                drawPath(
                    path = tailPath,
                    color = MascotAmberDeep,
                    style = Stroke(width = w * 0.13f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )
                drawPath(
                    path = tailPath,
                    color = MascotAmber,
                    style = Stroke(width = w * 0.11f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )
                drawCircle(
                    color = MascotCream,
                    radius = w * 0.055f,
                    center = Offset(w * 0.09f, h * 0.33f)
                )

                // Laptop: dark slab he sits on, softer corners now.
                drawRoundRect(
                    color = MascotLaptop,
                    topLeft = Offset(w * 0.02f, h * 0.86f),
                    size = Size(w * 0.96f, h * 0.10f),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                )
                // Keyboard edge line.
                drawLine(
                    color = MascotLaptopEdge,
                    start = Offset(w * 0.08f, h * 0.885f),
                    end = Offset(w * 0.92f, h * 0.885f),
                    strokeWidth = h * 0.012f
                )

                // Ears: small and rounded now, not tall and pointed —
                // a rounded tip via a quadratic curve, cream inner ears.
                val leftEar = Path().apply {
                    moveTo(w * 0.27f, h * 0.30f)
                    lineTo(w * 0.30f, h * 0.13f)
                    quadraticBezierTo(w * 0.335f, h * 0.06f, w * 0.375f, h * 0.11f)
                    lineTo(w * 0.44f, h * 0.24f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(w * 0.73f, h * 0.30f)
                    lineTo(w * 0.70f, h * 0.13f)
                    quadraticBezierTo(w * 0.665f, h * 0.06f, w * 0.625f, h * 0.11f)
                    lineTo(w * 0.56f, h * 0.24f)
                    close()
                }
                drawPath(leftEar, MascotAmber)
                drawPath(rightEar, MascotAmber)
                val leftInnerEar = Path().apply {
                    moveTo(w * 0.30f, h * 0.26f)
                    lineTo(w * 0.325f, h * 0.15f)
                    lineTo(w * 0.385f, h * 0.21f)
                    close()
                }
                val rightInnerEar = Path().apply {
                    moveTo(w * 0.70f, h * 0.26f)
                    lineTo(w * 0.675f, h * 0.15f)
                    lineTo(w * 0.615f, h * 0.21f)
                    close()
                }
                drawPath(leftInnerEar, MascotCream)
                drawPath(rightInnerEar, MascotCream)

                // Head: a rounder, wider amber oval — the face is a
                // soft circle now, not a tall oval.
                drawOval(
                    color = MascotAmber,
                    topLeft = Offset(w * 0.17f, h * 0.20f),
                    size = Size(w * 0.66f, h * 0.46f)
                )
                // Cheek tufts: soft round bumps at the sides, not sharp
                // triangles — they keep the fox silhouette while the
                // face stays round. Plush pass: a deeper-amber rim
                // behind each tuft, offset slightly outward, so the
                // cheeks read fluffy, not flat.
                drawOval(
                    color = MascotAmberDeep,
                    topLeft = Offset(w * 0.115f, h * 0.47f),
                    size = Size(w * 0.10f, h * 0.15f)
                )
                drawOval(
                    color = MascotAmberDeep,
                    topLeft = Offset(w * 0.765f, h * 0.47f),
                    size = Size(w * 0.10f, h * 0.15f)
                )
                drawOval(
                    color = MascotAmber,
                    topLeft = Offset(w * 0.13f, h * 0.48f),
                    size = Size(w * 0.09f, h * 0.14f)
                )
                drawOval(
                    color = MascotAmber,
                    topLeft = Offset(w * 0.78f, h * 0.48f),
                    size = Size(w * 0.09f, h * 0.14f)
                )

                // White muzzle and chest — wider and rounder to match
                // the rounder face.
                drawOval(
                    color = MascotCream,
                    topLeft = Offset(w * 0.30f, h * 0.46f),
                    size = Size(w * 0.40f, h * 0.22f)
                )
                drawRoundRect(
                    color = MascotCream,
                    topLeft = Offset(w * 0.34f, h * 0.66f),
                    size = Size(w * 0.32f, h * 0.14f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                )

                // Blush: soft rose dots on the chubby cheeks, just
                // outside the muzzle — the cute touch. Small and
                // muted, so he stays a calm mentor, not a baby.
                drawCircle(
                    color = MascotBlush,
                    radius = w * 0.028f,
                    center = Offset(w * 0.27f, h * 0.50f)
                )
                drawCircle(
                    color = MascotBlush,
                    radius = w * 0.028f,
                    center = Offset(w * 0.73f, h * 0.50f)
                )

                // Headset band: arc over the top of the head, worn over
                // the ear bases. Widened to fit the rounder head.
                drawArc(
                    color = MascotInk,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.17f, h * 0.03f),
                    size = Size(w * 0.66f, h * 0.44f),
                    style = Stroke(width = w * 0.04f)
                )
                // Ear cups: two dark rounded slabs at the sides.
                drawRoundRect(
                    color = MascotInk,
                    topLeft = Offset(w * 0.10f, h * 0.30f),
                    size = Size(w * 0.07f, h * 0.20f),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                )
                drawRoundRect(
                    color = MascotInk,
                    topLeft = Offset(w * 0.83f, h * 0.30f),
                    size = Size(w * 0.07f, h * 0.20f),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                )
                // Mic boom: thin line from the right cup to the muzzle,
                // with a small mic dot at the end.
                drawLine(
                    color = MascotInk,
                    start = Offset(w * 0.86f, h * 0.48f),
                    end = Offset(w * 0.72f, h * 0.56f),
                    strokeWidth = w * 0.015f
                )
                drawCircle(
                    color = MascotInk,
                    radius = w * 0.02f,
                    center = Offset(w * 0.72f, h * 0.56f)
                )

                // Eyes: bigger now, dark ink circles with a small
                // cream sparkle — the main cute change. Blink: the
                // eyes close into a soft downward curve (a happy
                // closed eye), same centres, so the face never shifts.
                val eyeY = h * 0.38f
                if (eyesOpen) {
                    drawCircle(
                        color = MascotInk,
                        radius = w * 0.045f,
                        center = Offset(w * 0.36f, eyeY)
                    )
                    drawCircle(
                        color = MascotInk,
                        radius = w * 0.045f,
                        center = Offset(w * 0.64f, eyeY)
                    )
                    // Sparkles: tiny cream dots, up and to the right
                    // in each eye — slightly bigger in the plush pass.
                    drawCircle(
                        color = MascotCream,
                        radius = w * 0.014f,
                        center = Offset(w * 0.375f, eyeY - h * 0.018f)
                    )
                    drawCircle(
                        color = MascotCream,
                        radius = w * 0.014f,
                        center = Offset(w * 0.655f, eyeY - h * 0.018f)
                    )
                } else {
                    drawArc(
                        color = MascotInk,
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(w * 0.315f, eyeY - h * 0.01f),
                        size = Size(w * 0.09f, h * 0.05f),
                        style = Stroke(width = w * 0.012f)
                    )
                    drawArc(
                        color = MascotInk,
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(w * 0.595f, eyeY - h * 0.01f),
                        size = Size(w * 0.09f, h * 0.05f),
                        style = Stroke(width = w * 0.012f)
                    )
                }

                // Round glasses: thin ink rings around the bigger eyes,
                // a bridge between them, temple arms to the ear cups.
                // The rings stay when the eyes blink — only the eyes
                // close.
                drawCircle(
                    color = MascotInk,
                    radius = w * 0.068f,
                    center = Offset(w * 0.36f, eyeY),
                    style = Stroke(width = w * 0.008f)
                )
                drawCircle(
                    color = MascotInk,
                    radius = w * 0.068f,
                    center = Offset(w * 0.64f, eyeY),
                    style = Stroke(width = w * 0.008f)
                )
                drawLine(
                    color = MascotInk,
                    start = Offset(w * 0.428f, eyeY),
                    end = Offset(w * 0.572f, eyeY),
                    strokeWidth = w * 0.008f
                )
                drawLine(
                    color = MascotInk,
                    start = Offset(w * 0.292f, eyeY),
                    end = Offset(w * 0.17f, h * 0.36f),
                    strokeWidth = w * 0.008f
                )
                drawLine(
                    color = MascotInk,
                    start = Offset(w * 0.708f, eyeY),
                    end = Offset(w * 0.83f, h * 0.36f),
                    strokeWidth = w * 0.008f
                )

                // Nose: small black dot on the muzzle; smile arc below.
                drawCircle(
                    color = MascotInk,
                    radius = w * 0.032f,
                    center = Offset(w * 0.50f, h * 0.50f)
                )
                drawArc(
                    color = MascotInk,
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(w * 0.44f, h * 0.54f),
                    size = Size(w * 0.12f, h * 0.06f),
                    style = Stroke(width = w * 0.012f)
                )

                // Paws resting forward on the laptop edge — rounder
                // and a touch bigger now.
                drawCircle(
                    color = MascotAmber,
                    radius = w * 0.055f,
                    center = Offset(w * 0.30f, h * 0.82f)
                )
                drawCircle(
                    color = MascotAmber,
                    radius = w * 0.055f,
                    center = Offset(w * 0.70f, h * 0.82f)
                )
}

@Composable
fun MascotTyping(
    modifier: Modifier = Modifier,
    codeSnippet: String = "fun main() { }",
    showTerminal: Boolean = true,
    compact: Boolean = false
) {
    val reducedMotion = LocalReducedMotion.current
    val palette = LocalVibePalette.current
    var typedCount by remember(codeSnippet) {
        mutableIntStateOf(if (reducedMotion) codeSnippet.length else 0)
    }

    // Typing loop — full motion only. Under reduced motion the count stays
    // at the full length. N-B-02: the effect is hoisted out of the `if`, so
    // turning reduced motion on while the card is open cancels the running
    // loop and pins the complete code line instead of a half-typed one.
    LaunchedEffect(codeSnippet, reducedMotion) {
        if (reducedMotion) {
            typedCount = codeSnippet.length
            return@LaunchedEffect
        }
        while (true) {
            for (i in 1..codeSnippet.length) {
                typedCount = i
                delay(MASCOT_TYPE_DELAY_MS)
            }
            delay(MASCOT_TYPE_HOLD_MS)
            typedCount = 0
            delay(MASCOT_TYPE_RESET_MS)
        }
    }

    // Bob with the keystrokes: even counts rest, odd counts lift 2dp.
    // Under reduced motion the count never changes, so he sits still.
    val bobDp = if (typedCount % 2 == 0) 0.dp else (-2).dp
    val shownCode = codeSnippet.take(typedCount)
    // Blink: the eyes close while the count is at zero — the 300 ms
    // reset gap between typing cycles. Under reduced motion the count
    // never reaches zero, so the eyes stay open.
    val eyesOpen = typedCount != 0

    Row(
        modifier = modifier
            .then(if (compact) Modifier else Modifier.fillMaxWidth())
            .testTag("mascot_typing"),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Fux, cuter and plush: round face, small rounded ears, big
        // sparkling eyes, chubby blushed cheeks, white muzzle and
        // chest, black headset with mic boom, round glasses, paws on
        // the dark laptop below, bushy tail curling into a "§".
        Box(
            modifier = Modifier
                .size(
                    width = if (compact) 56.dp else 96.dp,
                    height = if (compact) 52.dp else 88.dp
                )
                .offset(y = bobDp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawMascotFigure(eyesOpen = eyesOpen)
            }
        }

        // Terminal bubble: fixed width, so it never resizes as the
        // characters appear. The caret block is static, never blinking,
        // so it is still under reduced motion as well. Greetings,
        // feedback and empty states show just the fox.
        if (showTerminal) Box(
            modifier = Modifier
                .width((codeSnippet.length * 8 + 40).dp)
                .background(
                    palette.elevatedSurface,
                    RoundedCornerShape(DsSpace.sm)
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = shownCode,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace
                    ),
                    color = palette.textSecondary,
                    maxLines = 1,
                    modifier = Modifier.testTag("mascot_typing_code")
                )
                Box(
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(width = 7.dp, height = 14.dp)
                        .background(
                            palette.primaryAccent,
                            RoundedCornerShape(2.dp)
                        )
                )
            }
        }
    }
}
