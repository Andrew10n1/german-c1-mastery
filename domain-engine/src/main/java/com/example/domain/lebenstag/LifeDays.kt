package com.example.domain.lebenstag

import com.example.domain.alltag.AlltagDrillPlanner
import com.example.domain.alltag.AlltagExpression
import com.example.domain.alltag.AlltagLibrary
import com.example.domain.alltag.AlltagProgress
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lebenstage (13 Dec 2026, owner direction: "simulate my real life"). Story-style practice days built on Andrés's week:
 * a shift at the plant, a training evening, match day, a free day in Stuttgart. Each day is a run of scenes; in each
 * scene people talk to him (fast, informal, partly Swabian), he answers by voice or keyboard, and the pack phrases of
 * that situation come in as the native-phrase drill.
 *
 * Provenance (owner rule 1): the scenes, the characters and their lines are KI-written ([LifeDayBook.authorship] "ki")
 * and every screen says so. Real are the phrases (Wiktionary via the Alltagsdeutsch packs) and the listening breaks
 * (talk podcasts with the publisher's transcript, [LifeScene.isListening]).
 */
data class SceneLine(val who: String, val text: String, /** Standard German for a dialect line (KI-written too). */ val standard: String? = null)

data class GistCheck(val question: String, val options: List<String>, val answer: Int)

data class LifeScene(
    val id: String,
    /** "szene" (people talk, you answer) or "hoeren" (real podcast dictation). */
    val kind: String,
    val time: String,
    val place: String,
    /** Alltag pack id: arbeit, fussball, alltag. */
    val pack: String,
    val situation: String?,
    val functions: List<String>,
    val setup: String,
    val lines: List<SceneLine>,
    val gist: GistCheck?,
    val task: String,
    val partnerRole: String,
    /** Hand-picked pack expressions (Wiktionary entries) that fit this moment; tried before the keyword-sorted pool. */
    val phrases: List<String> = emptyList()
) {
    val isListening: Boolean get() = kind == "hoeren"
    val hasDialect: Boolean get() = lines.any { it.standard != null }
}

data class LifeDay(
    val id: String,
    val title: String,
    val kicker: String,
    /** ISO weekdays (1 = Monday) on which this day mirrors Andrés's real week. */
    val weekdays: List<Int>,
    val intro: String,
    val scenes: List<LifeScene>
) {
    val speakingScenes: List<LifeScene> get() = scenes.filterNot { it.isListening }
}

data class LifeDayBook(val authorship: String, val note: String, val days: List<LifeDay>) {
    fun day(id: String): LifeDay? = days.firstOrNull { it.id == id }

    companion object {
        val EMPTY = LifeDayBook("ki", "", emptyList())
    }
}

object LifeDayParser {
    const val ASSET = "c1_lebenstage.json"

    fun parse(raw: String): LifeDayBook {
        val root = JSONObject(raw)
        val days = root.optJSONArray("days").objects().map { d ->
            LifeDay(
                id = d.getString("id"),
                title = d.getString("titleDe"),
                kicker = d.optString("kickerDe"),
                weekdays = d.optJSONArray("weekdays").ints(),
                intro = d.optString("introDe"),
                scenes = d.optJSONArray("scenes").objects().map { s ->
                    LifeScene(
                        id = s.getString("id"),
                        kind = s.optString("kind", "szene"),
                        time = s.optString("time"),
                        place = s.optString("place"),
                        pack = s.optString("pack", "alltag"),
                        situation = s.optString("situation").ifBlank { null },
                        functions = s.optJSONArray("functions").strings(),
                        setup = s.optString("setupDe"),
                        lines = s.optJSONArray("lines").objects().map {
                            SceneLine(it.getString("who"), it.getString("text"), it.optString("std").ifBlank { null })
                        },
                        gist = s.optJSONObject("gist")?.let { g ->
                            val options = g.optJSONArray("options").strings()
                            val answer = g.optInt("answer", -1)
                            if (options.size >= 2 && answer in options.indices) GistCheck(g.optString("q"), options, answer) else null
                        },
                        task = s.optString("taskDe"),
                        partnerRole = s.optString("partnerRoleDe"),
                        phrases = s.optJSONArray("phrases").strings()
                    )
                }
            )
        }
        return LifeDayBook(root.optString("authorship", "ki"), root.optString("noteDe"), days)
    }

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

    private fun JSONArray?.strings(): List<String> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { optString(it).ifBlank { null } }

    private fun JSONArray?.ints(): List<Int> =
        if (this == null) emptyList() else (0 until length()).map { optInt(it) }
}

/** Navigation and evidence are separate: old receipts did not distinguish skips from practice. */
enum class LifeSceneOutcome { Practiced, Skipped }

data class LifeDayProgress(
    val doneScenes: Set<String> = emptySet(),
    val lastDay: Long = -1,
    val finishedRuns: Int = 0,
    val practiced: Set<String> = emptySet(),
    val skipped: Set<String> = emptySet(),
) {
    fun encode(): String = listOf(lastDay.toString(), finishedRuns.toString(), doneScenes.sorted().joinToString(","),
        practiced.sorted().joinToString(","), skipped.sorted().joinToString(",")).joinToString(";")

    companion object {
        fun decode(raw: String?): LifeDayProgress {
            val parts = raw?.split(';') ?: return LifeDayProgress()
            if (parts.size < 3) return LifeDayProgress()
            fun ids(i: Int) = parts.getOrNull(i)?.split(',').orEmpty().filter { it.isNotBlank() }.toSet()
            val visits = ids(2)
            val practiced = ids(3) intersect visits
            return LifeDayProgress(visits, parts[0].toLongOrNull() ?: -1, parts[1].toIntOrNull() ?: 0,
                practiced, (ids(4) intersect visits) - practiced)
        }
    }
}

object LifeDayPlanner {
    /** Phrases offered per scene. */
    const val PHRASES_PER_SCENE = 2

    /**
     * The day that mirrors today's real weekday (shift Mon/Wed/Fri, training Tue/Thu, match Sat, Stuttgart Sun). If
     * that day was already finished today, the day played longest ago comes next.
     */
    fun suggested(book: LifeDayBook, isoWeekday: Int, today: Long, progress: (String) -> LifeDayProgress): LifeDay? {
        if (book.days.isEmpty()) return null
        val mirror = book.days.firstOrNull { isoWeekday in it.weekdays } ?: book.days.first()
        val p = progress(mirror.id)
        val finishedToday = p.lastDay == today && mirror.scenes.all { it.id in p.doneScenes }
        if (!finishedToday) return mirror
        return book.days.filter { it.id != mirror.id }.minByOrNull { progress(it.id).lastDay } ?: mirror
    }

    /** The scene to resume at: the first one not done in today's run (a new day starts from the top). */
    fun resumeIndex(day: LifeDay, p: LifeDayProgress, today: Long): Int {
        if (p.lastDay != today) return 0
        val i = day.scenes.indexOfFirst { it.id !in p.doneScenes }
        return if (i < 0) 0 else i
    }

    fun recordScene(p: LifeDayProgress, day: LifeDay, sceneId: String, today: Long, outcome: LifeSceneOutcome): LifeDayProgress {
        if (day.scenes.none { it.id == sceneId }) return p
        val active = if (p.lastDay == today) p else restart(p, today)
        val visits = active.doneScenes + sceneId
        val practiced = if (outcome == LifeSceneOutcome.Practiced) active.practiced + sceneId else active.practiced
        val skipped = if (sceneId in practiced) active.skipped - sceneId else active.skipped + sceneId
        val reachedEnd = day.scenes.all { it.id in visits } && !day.scenes.all { it.id in active.doneScenes }
        return LifeDayProgress(visits, today, active.finishedRuns + if (reachedEnd) 1 else 0, practiced, skipped)
    }

    fun restart(p: LifeDayProgress, today: Long) = LifeDayProgress(lastDay = today, finishedRuns = p.finishedRuns)

    /** The scene's hand-picked phrases that exist in the library, in their listed order. */
    fun curated(scene: LifeScene, library: AlltagLibrary): List<AlltagExpression> =
        scene.phrases.mapNotNull { p -> library.expressions.firstOrNull { it.expression == p } }

    /**
     * The candidate phrases for a scene, most fitting first: the situation's entries that serve one of the scene's
     * communicative functions, then the rest of the situation, then the pack's entries for those functions (thin
     * situations such as "Eltern und Verein" borrow from the whole pack).
     */
    fun scenePool(scene: LifeScene, library: AlltagLibrary): List<AlltagExpression> {
        val fns = scene.functions.toSet()
        val situation = scene.situation?.let { library.inSituation(it) }.orEmpty()
        val pack = library.inPack(scene.pack)
        val fit = situation.filter { e -> e.functions.any { it in fns } }
        val packFit = pack.filter { e -> e.functions.any { it in fns } }
        return (curated(scene, library) + fit + situation + packFit).distinctBy { it.id }
    }

    /**
     * Phrases to bring into this scene: the drill planner's order (due and unmastered first, unseen before seen)
     * applied to the hand-picked phrases first, then the function-fitting part, so a scene about refusing offers
     * ways to refuse.
     */
    fun targets(
        scene: LifeScene,
        library: AlltagLibrary,
        progress: (String) -> AlltagProgress,
        today: Long,
        size: Int = PHRASES_PER_SCENE
    ): List<AlltagExpression> {
        if (scene.isListening) return emptyList()
        val picked = curated(scene, library)
        val pool = scenePool(scene, library)
        val fns = scene.functions.toSet()
        val (fit, rest) = pool.partition { e -> e.functions.any { it in fns } }
        val out = ArrayList<AlltagExpression>()
        for (group in listOf(picked, fit, rest)) {
            if (out.size >= size) break
            out += AlltagDrillPlanner.deck(group.filter { e -> out.none { it.id == e.id } }, progress, today, size - out.size)
        }
        return out.take(size)
    }
}

/** End-of-day numbers, from what really happened in the run (nothing estimated). */
data class LifeDayRecap(
    val scenesDone: Int,
    val scenesTotal: Int,
    val replies: Int,
    val phrasesUsed: List<String>,
    val gistRight: Int,
    val gistAsked: Int,
    val averageNaturalness: Int?
) {
    companion object {
        fun of(day: LifeDay, done: Set<String>, replies: Int, phrasesUsed: List<String>, gistRight: Int, gistAsked: Int, scores: List<Int>): LifeDayRecap =
            LifeDayRecap(
                scenesDone = day.scenes.count { it.id in done },
                scenesTotal = day.scenes.size,
                replies = replies,
                phrasesUsed = phrasesUsed.distinct(),
                gistRight = gistRight,
                gistAsked = gistAsked,
                averageNaturalness = if (scores.isEmpty()) null else scores.sum() / scores.size
            )
    }
}
