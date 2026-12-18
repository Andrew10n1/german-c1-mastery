package com.example.domain.engine

import com.example.domain.model.C1QuizItem
import com.example.domain.model.SlideCheckpoint
import com.example.domain.model.VisualLessonModule

/**
 * Short module checks (feature review #15, later item 3): a few quick tasks
 * from a module's OWN content that test real ability. Not exam prep — no
 * Goethe/TestDaF wording, no band labels, no invented C1 score.
 *
 * Every task traces to existing authored content; no new questions are made up.
 * Unavailable sources yield fewer tasks with an honest state, never a fake item.
 */
object ModuleCheckEngine {

    sealed interface Task {
        data class Choice(
            val id: String,
            val prompt: String,
            val options: List<String>,
            val correctIndex: Int,
            val explanation: String,
            val source: Source,
            val pillar: com.example.domain.model.C1Pillar,
            val quizItem: C1QuizItem? = null,
            val slideIndex: Int? = null,
            val checkpoint: SlideCheckpoint? = null
        ) : Task
    }

    enum class Source { SLIDE_CHECKPOINT, QUIZ_PROBE }

    data class Check(
        val moduleId: String,
        val titleDe: String,
        val tasks: List<Task>,
        val noteDe: String
    ) {
        val totalQuestions: Int get() = tasks.size
    }

    /** Deterministic assembly from existing content only. */
    fun build(
        module: VisualLessonModule,
        quizPool: List<C1QuizItem>,
        maxTasks: Int = 3
    ): Check {
        val tasks = mutableListOf<Task>()

        // 1. The module's own slide checkpoint (first tap only in the UI).
        module.slides.forEachIndexed { index, slide ->
            slide.checkpoint?.let { cp ->
                if (tasks.size < maxTasks) {
                    tasks += Task.Choice(
                        id = "checkpoint_${module.id}_${slide.id}",
                        prompt = cp.prompt, options = cp.options, correctIndex = cp.correctIndex,
                        explanation = cp.feedback, source = Source.SLIDE_CHECKPOINT,
                        pillar = module.pillar, slideIndex = index, checkpoint = cp
                    )
                }
            }
        }

        // 2. Curated quiz probes for the same pillar, preferring non-AI items.
        quizPool.filter { it.pillar == module.pillar }
            .sortedWith(compareBy({ it.isAiGenerated }, { it.id }))
            .forEach { item ->
                if (tasks.size < maxTasks && tasks.none { it is Task.Choice && it.id == "quiz_${item.id}" }) {
                    tasks += Task.Choice(
                        id = "quiz_${item.id}",
                        prompt = item.promptDe, options = item.options, correctIndex = item.correctIndex,
                        explanation = item.explanationDe, source = Source.QUIZ_PROBE,
                        pillar = module.pillar, quizItem = item
                    )
                }
            }

        return Check(
            moduleId = module.id,
            titleDe = module.title,
            tasks = tasks,
            noteDe = when (tasks.size) {
                0 -> "Für dieses Modul ist kein Ergebnis möglich."
                1 -> "Eine Aufgabe aus diesem Modul · dein Ergebnis fließt in deinen Coach ein · kein amtliches Ergebnis."
                else -> "${tasks.size} Aufgaben aus diesem Modul · dein Ergebnis fließt in deinen Coach ein · kein amtliches Ergebnis."
            }
        )
    }

    /** Honest score: null unless every task was answered on first choice. */
    fun scorePercent(firstChoiceCorrect: Map<String, Boolean>, check: Check): Int? {
        if (check.tasks.isEmpty() || firstChoiceCorrect.size != check.tasks.size) return null
        val ids = check.tasks.map { (it as Task.Choice).id }
        if (ids.any { it !in firstChoiceCorrect }) return null
        val correct = ids.count { firstChoiceCorrect[it] == true }
        return ((correct.toFloat() / check.tasks.size) * 100).toInt()
    }

    /** Only neutral, non-exam wording is allowed in a check title/note. */
    fun isExamFree(text: String): Boolean {
        val banned = listOf("goethe", "testdaf", "telc", "prüfung", "exam", "mock", "bestanden", "zertifikat")
        val lower = text.lowercase()
        return banned.none { lower.contains(it) }
    }
}
