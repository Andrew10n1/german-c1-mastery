package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.ds.DsShape
import com.example.ui.theme.LocalVibePalette

/**
 * App-made concept graphics for authentic sources (articles, podcasts, radio).
 * The source itself is never altered or imitated: the card is labelled as an
 * app graphic, keyed to the source's GENRE (how this kind of text is built),
 * and only shown when the genre is recognised. Unknown sources get no graphic.
 */
enum class SourceGenre(val titleDe: String, val subtitleDe: String) {
    ARGUMENT_MAP("Argumentationskarte", "So baut ein Meinungsbeitrag seine Position auf"),
    FIVE_W_GRID("Nachrichten-Raster", "Die fünf W-Fragen einer Meldung"),
    CAUSE_CHAIN("Ursache-Wirkung-Kette", "So erklärt ein Wissensbeitrag einen Vorgang"),
    COLLOQUIAL_CHUNKS("Alltagssprache entschlüsseln", "Häufige Wendungen. Die Bedeutung hängt vom Kontext ab.")
}

data class SourceVisualNode(val label: String, val hint: String)

data class SourceGenreSpec(
    val nodes: List<SourceVisualNode>,
    val connectorsHeadingDe: String,
    val connectors: List<String>
)

fun sourceGenreSpec(genre: SourceGenre): SourceGenreSpec = when (genre) {
    SourceGenre.ARGUMENT_MAP -> SourceGenreSpec(
        nodes = listOf(
            SourceVisualNode("These", "Welche Position vertritt der Text?"),
            SourceVisualNode("Argument", "Womit wird sie gestützt?"),
            SourceVisualNode("Gegenargument", "Welcher Einwand wird genannt?"),
            SourceVisualNode("Fazit", "Wie wird abgewogen?")
        ),
        connectorsHeadingDe = "Verbinder beim Lesen und Hören",
        connectors = listOf("einerseits … andererseits", "zwar … aber", "dennoch", "folglich", "demgegenüber")
    )
    SourceGenre.FIVE_W_GRID -> SourceGenreSpec(
        nodes = listOf(
            SourceVisualNode("Wer", "Person oder Institution"),
            SourceVisualNode("Was", "Das Ereignis oder die Entscheidung"),
            SourceVisualNode("Wann", "Zeitpunkt oder Frist"),
            SourceVisualNode("Wo", "Ort oder Zuständigkeit"),
            SourceVisualNode("Warum", "Grund oder Anlass")
        ),
        connectorsHeadingDe = "Typische Verben in Meldungen",
        connectors = listOf("teilte mit", "kündigte an", "forderte", "wies zurück", "beschloss")
    )
    SourceGenre.CAUSE_CHAIN -> SourceGenreSpec(
        nodes = listOf(
            SourceVisualNode("Ursache", "Was löst den Vorgang aus?"),
            SourceVisualNode("Vorgang", "Was passiert dabei?"),
            SourceVisualNode("Folge", "Was ist das Ergebnis?")
        ),
        connectorsHeadingDe = "Kausale Verbinder",
        connectors = listOf("weil", "dadurch", "infolgedessen", "führt zu", "beruht auf")
    )
    SourceGenre.COLLOQUIAL_CHUNKS -> SourceGenreSpec(
        nodes = listOf(
            SourceVisualNode("Passt schon", "meist: ist in Ordnung"),
            SourceVisualNode("Das nervt", "meist: das stört mich"),
            SourceVisualNode("Keine Ahnung", "meist: ich weiß es nicht")
        ),
        connectorsHeadingDe = "Füllwörter im Gespräch",
        connectors = listOf("halt", "eigentlich", "irgendwie", "mal", "ja")
    )
}

/** Returns the genre for a source, or null when it is not recognised (no graphic then). */
fun sourceGenreFor(vararg hints: String?): SourceGenre? {
    val text = hints.filterNotNull().joinToString(" ").lowercase()
    if (text.isBlank()) return null
    fun has(vararg keys: String) = keys.any { text.contains(it) }
    return when {
        has("easy german", "rasenfunk", "deutschland3000", "landesschau", "lohnt sich das") -> SourceGenre.COLLOQUIAL_CHUNKS
        has("quarks", "swr wissen", "terra x", "scinexx", "einstein", "planet wissen") -> SourceGenre.CAUSE_CHAIN
        has("tagesschau", "tagesthemen", "zdfheute", "zdf heute", "deutsche welle", "dw.com", "nachrichten") -> SourceGenre.FIVE_W_GRID
        has("deutschlandfunk", "dlf", "zeit.de", "die zeit", "zeit online", "kommentar") -> SourceGenre.ARGUMENT_MAP
        else -> null
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SourceGenreVisualCard(genre: SourceGenre, modifier: Modifier = Modifier, flat: Boolean = false) {
    val palette = LocalVibePalette.current
    val spec = sourceGenreSpec(genre)
    val colors: List<Color> = listOf(palette.primaryAccent, palette.secondaryAccent, palette.goldAccent, palette.tertiaryAccent, palette.primaryAccent)
    // flat = true: used inside another card (no card in card, 3 Dec 2026, Instinct): no fill,
    // no outline, a divider on top instead.
    Surface(
        modifier = modifier.fillMaxWidth().testTag("source_genre_visual_${genre.name}"),
        shape = RoundedCornerShape(palette.visualStyle.heroRadiusDp.dp),
        color = if (flat) Color.Transparent else palette.cardSurface,
        border = if (flat) null else BorderStroke(1.2.dp, palette.borderStroke)
    ) {
        Column(modifier = Modifier.padding(if (flat) PaddingValues(vertical = 10.dp) else PaddingValues(14.dp)), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            if (flat) androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(1.dp).background(palette.borderStroke.copy(alpha = 0.6f)))
            Text(
                "APP-GRAFIK · NICHT VOM ANBIETER",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textSecondary
            )
            Text(genre.titleDe, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
            Text(genre.subtitleDe, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            spec.nodes.forEachIndexed { index, node ->
                val color = colors[index % colors.size]
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = DsShape.pill, color = color.copy(alpha = 0.18f), border = BorderStroke(1.dp, color.copy(alpha = 0.6f))) {
                        Text(
                            "${index + 1} · ${node.label}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(node.hint, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
            Text(
                spec.connectorsHeadingDe.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryAccent
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                spec.connectors.forEach { c ->
                    Surface(
                        shape = DsShape.pill,
                        color = palette.elevatedSurface,
                        border = BorderStroke(1.dp, palette.borderStroke)
                    ) {
                        Text(c, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                }
            }
        }
    }
}
