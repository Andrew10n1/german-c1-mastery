package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.CurriculumCoverageAnalyzer
import com.example.ui.ds.DsGhostAction
import com.example.ui.ds.DsSectionHeader
import com.example.ui.ds.DsSpace
import com.example.ui.ds.GlassPanel
import com.example.ui.ds.HubAccent
import com.example.ui.theme.LocalVibePalette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** A read-only view of the installed syllabus, separate from learner evidence. */
internal data class CoverageIndex(
    val unitTitles: Map<String, String>,
    val report: CurriculumCoverageAnalyzer.Report
) {
    val mapped = report.mappings.filter { it.unitId in unitTitles && it.ability.isNotBlank() }
        .associateBy { it.unitId }
    val grammarGaps = report.grammarCoverage.filterNot { item -> item.coveringUnitIds.any(unitTitles::containsKey) }
    val functionGaps = report.functionCoverage.filterNot { item -> item.coveringUnitIds.any(unitTitles::containsKey) }
}

internal fun readCoverageIndex(mapJson: String, bundleJson: String): CoverageIndex {
    val units = JSONObject(bundleJson).getJSONArray("curriculumUnits")
    val unitsByTitle = buildMap {
        for (i in 0 until units.length()) {
            val unit = units.getJSONObject(i)
            val id = unit.getString("id").trim()
            val title = unit.optString("title").trim()
            require(id.isNotEmpty() && title.isNotEmpty() && !containsKey(id))
            put(id, title)
        }
    }
    require(unitsByTitle.isNotEmpty())
    return CoverageIndex(unitsByTitle, CurriculumCoverageAnalyzer.analyze(mapJson, unitsByTitle.keys.toList()))
}

internal fun installedCoverage(context: Context): CoverageIndex {
    fun read(name: String) = context.assets.open(name).bufferedReader().use { it.readText() }
    return readCoverageIndex(read("c1_curriculum_map.json"), read("c1_repo_bundle.json"))
}

private sealed interface CoverageLoad {
    data object Loading : CoverageLoad
    data object Failed : CoverageLoad
    data class Ready(val index: CoverageIndex) : CoverageLoad
}

@Composable
internal fun CurriculumCoverageSection(read: (Context) -> CoverageIndex = ::installedCoverage) {
    val context = LocalContext.current.applicationContext
    val palette = LocalVibePalette.current
    var result by remember(context, read) { mutableStateOf<CoverageLoad>(CoverageLoad.Loading) }
    var retry by remember { mutableIntStateOf(0) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(context, read, retry) {
        result = CoverageLoad.Loading
        result = try {
            CoverageLoad.Ready(withContext(Dispatchers.IO) { read(context) })
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            CoverageLoad.Failed
        }
    }
    GlassPanel {
        DsSectionHeader(title = "Lehrplan-Abdeckung")
        Text("Was im Lehrplan enthalten ist. Keine Bewertung deines Könnens.",
            style = MaterialTheme.typography.bodySmall, color = palette.textSecondary,
            modifier = Modifier.testTag("coverage_scope"))
        when (val current = result) {
            CoverageLoad.Loading -> Text("Lehrplan wird geladen …", color = palette.textSecondary,
                modifier = Modifier.testTag("coverage_loading").semantics { liveRegion = LiveRegionMode.Polite })
            CoverageLoad.Failed -> {
                Text("Der installierte Lehrplan konnte nicht gelesen werden. Dein Lernstand bleibt davon unberührt.",
                    color = palette.textPrimary,
                    modifier = Modifier.testTag("coverage_failed").semantics { liveRegion = LiveRegionMode.Polite })
                DsGhostAction("Erneut laden", { if (result == CoverageLoad.Failed) { result = CoverageLoad.Loading; retry++ } },
                    testTag = "coverage_retry")
            }
            is CoverageLoad.Ready -> {
                val index = current.index
                val large = LocalDensity.current.fontScale > 1.2f
                val ratios: @Composable () -> Unit = {
                    CoverageRatio("Grammatik", index.report.grammarCoverage.size, index.grammarGaps.size, "coverage_grammar")
                    CoverageRatio("Sprachhandlungen", index.report.functionCoverage.size, index.functionGaps.size, "coverage_functions")
                }
                if (large) Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm), content = { ratios() })
                else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DsSpace.lg)) { ratios() }

                Text("${index.mapped.size} von ${index.unitTitles.size} Einheiten mit Kann-Beschreibung",
                    style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.testTag("coverage_units"))
                val linked = HubAccent.Coach.glow
                val unlinked = palette.textSecondary.copy(alpha = .35f)
                Canvas(Modifier.fillMaxWidth().height(10.dp).testTag("coverage_unit_strip")) {
                    val step = size.width / index.unitTitles.size
                    val cell = step * .72f
                    index.unitTitles.keys.forEachIndexed { i, id ->
                        drawRoundRect(if (id in index.mapped) linked else unlinked,
                            Offset(i * step, 0f), Size(cell, size.height), CornerRadius(2.dp.toPx()))
                    }
                }
                val gaps = (index.grammarGaps + index.functionGaps).map { it.de }
                if (gaps.isNotEmpty()) Text("Ohne zugeordnete Einheit: ${gaps.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, modifier = Modifier.testTag("coverage_gaps"))
                val missingUnits = index.unitTitles.filterKeys { it !in index.mapped }.values
                if (missingUnits.isNotEmpty()) Text("Ohne Kann-Beschreibung: ${missingUnits.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, modifier = Modifier.testTag("coverage_units_without_ability"))
                if (index.report.publishedReferenceGapIds.isNotEmpty()) Text(
                    "${index.report.publishedReferenceGapIds.size} Referenzthemen sind keinem Grammatikthema zugeordnet.",
                    style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                val entries = index.unitTitles.keys.mapNotNull(index.mapped::get)
                val grammarById = index.report.grammarCoverage.associate { it.id to it.de }
                entries.take(if (expanded) entries.size else 3).forEach { mapping ->
                    Column(Modifier.fillMaxWidth().padding(vertical = DsSpace.sm), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(requireNotNull(index.unitTitles[mapping.unitId]), style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary)
                        Text(mapping.ability, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = palette.textPrimary, modifier = Modifier.testTag("coverage_unit_${mapping.unitId}"))
                        val topics = mapping.grammarTopicIds.mapNotNull(grammarById::get)
                        if (topics.isNotEmpty()) Text(topics.joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary)
                    }
                }
                if (entries.size > 3) DsGhostAction(
                    text = if (expanded) "Weniger anzeigen" else "Alle ${entries.size} Kann-Beschreibungen",
                    onClick = { expanded = !expanded }, testTag = "fortschritt_curriculum_show_all")
            }
        }
    }
}

@Composable
private fun CoverageRatio(label: String, total: Int, uncovered: Int, tag: String) {
    val palette = LocalVibePalette.current
    Column(Modifier.testTag(tag), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
        if (total > 0) {
            Text("${total - uncovered} von $total", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text("zugeordnet", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        } else Text("Keine Themen im Lehrplan", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
    }
}
