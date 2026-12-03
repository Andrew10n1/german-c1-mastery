package com.example

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 3 Dec 2026 (Instinct): body, explanation, coach, example, phrase and instruction text
 * wraps fully. A `maxLines` is only allowed on list titles, single-line metadata, labels,
 * heroes and text inputs, and must say so with `// ellipsis-ok: <why>` on the same line.
 * Also bans hard `.take(n)` on displayed strings in the screens this pass cleaned.
 * Files owned by other lanes (Heute*, Coach debrief, article reader, session beats) are
 * listed in [otherLanes] and checked by those lanes when they migrate.
 */
class TextTruncationGuardTest {
    private val otherLanes = setOf(
        "AiContentReportDialog.kt", "ArticleReader.kt", "CoachDebriefScreen.kt", "DuInsights.kt",
        "ExamSimulationScreen.kt", "ExamStageHero.kt", "HeuteCover.kt", "SessionCover.kt",
        "TodayJourney.kt", "VisualSessionBeat.kt", "VocabWordCards.kt",
    )

    private fun mainSources(): List<File> {
        var dir: File? = File("").absoluteFile
        while (dir != null && !File(dir, "app/src/main/java").exists() && !File(dir, "src/main/java").exists()) dir = dir.parentFile
        val root = File(dir, "src/main/java").takeIf { it.exists() } ?: File(dir, "app/src/main/java")
        return root.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
    }

    @Test
    fun maxLinesIsAnnotatedOrOwnedByAnotherLane() {
        val offenders = mainSources()
            .filter { it.name !in otherLanes }
            .flatMap { f ->
                f.readLines().mapIndexedNotNull { i, line ->
                    if ("maxLines" in line && "ellipsis-ok" !in line && !line.trim().startsWith("//") && !line.trim().startsWith("*"))
                        "${f.name}:${i + 1}: ${line.trim()}" else null
                }
            }
        assertTrue("maxLines on body text (add '// ellipsis-ok: why' only for titles/labels):\n" + offenders.joinToString("\n"), offenders.isEmpty())
    }

    @Test
    fun noHardTakeOnDisplayedSpeechTexts() {
        val banned = listOf("transcript.take(", "situationDe.take(")
        val offenders = mainSources().flatMap { f ->
            f.readLines().mapIndexedNotNull { i, line ->
                if (banned.any { it in line }) "${f.name}:${i + 1}" else null
            }
        }
        assertTrue("hard take(n) on displayed text: $offenders", offenders.isEmpty())
    }
}
