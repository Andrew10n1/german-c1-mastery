package com.example.data.curriculum

import android.content.Context
import android.util.Log
import org.json.JSONObject

/**
 * Hörbuch (7 Dec 2026): real human audio + real public-domain text. Clips are cut from LibriVox
 * recordings (volunteer readers, public domain) on sentence boundaries; the transcript is the
 * sentence text of the Project Gutenberg book the readers used. Nothing here is written by us.
 * Sentence timings come from automatic speech recognition aligned to the book text and were not
 * checked by ear, which the labels say. One bad clip is skipped (logged); a missing file is an
 * empty library; a duplicate id keeps the first.
 */
data class HoerbuchSentence(val text: String, val startMs: Long, val endMs: Long, val paragraph: Int)

data class HoerbuchWork(
    val id: String,
    val title: String,
    val author: String,
    val year: Int,
    val register: String,
    val librivoxUrl: String,
    val textSource: String,
    val note: String
)

data class HoerbuchClip(
    val id: String,
    val workId: String,
    val sectionTitle: String,
    val reader: String,
    val durationSec: Double,
    /** Path under assets/hoerbuch/. */
    val audioFile: String,
    val matchCoverage: Double,
    val words: Int,
    val avgSentenceWords: Double,
    val rareShare: Double,
    val sentences: List<HoerbuchSentence>
) {
    val transcript: String get() = sentences.joinToString(" ") { it.text }

    /** Plain-language difficulty hints derived from the text itself (no judgement written by us). */
    val hintsDe: List<String>
        get() = buildList {
            if (avgSentenceWords >= 20.0) add("lange Sätze")
            if (rareShare >= 0.35) add("seltene Wörter")
        }
}

data class HoerbuchLabels(val audioDe: String, val textDe: String, val alignDe: String, val textNoteDe: String)

data class HoerbuchLibrary(
    val works: List<HoerbuchWork>,
    val clips: List<HoerbuchClip>,
    val labels: HoerbuchLabels
) {
    fun work(id: String): HoerbuchWork? = works.firstOrNull { it.id == id }
    fun clipsOf(workId: String): List<HoerbuchClip> = clips.filter { it.workId == workId }

    /** Credit line shown with every clip. */
    fun attributionDe(clip: HoerbuchClip): String {
        val w = work(clip.workId)
        val title = w?.let { "${it.author}: ${it.title}" } ?: clip.workId
        return "$title – gelesen von ${clip.reader} (LibriVox, gemeinfrei). Text: Projekt Gutenberg (${w?.textSource.orEmpty()}), gemeinfrei. " +
            "Aufnahme: ${w?.librivoxUrl.orEmpty()}"
    }

    companion object {
        val EMPTY = HoerbuchLibrary(emptyList(), emptyList(), HoerbuchLabels("", "", "", ""))
    }
}

object HoerbuchLoader {
    private const val TAG = "HoerbuchLoader"
    const val DIR = "hoerbuch"
    const val FILE = "$DIR/hoerbuch_clips.json"

    fun load(context: Context?): HoerbuchLibrary {
        if (context == null) return HoerbuchLibrary.EMPTY
        val raw = runCatching { context.assets.open(FILE).bufferedReader().use { it.readText() } }
            .onFailure { Log.w(TAG, "$FILE unreadable: ${it.message}") }.getOrNull() ?: return HoerbuchLibrary.EMPTY
        return runCatching { parse(JSONObject(raw)) }
            .onFailure { Log.w(TAG, "$FILE unparseable: ${it.message}") }.getOrDefault(HoerbuchLibrary.EMPTY)
    }

    fun parse(root: JSONObject): HoerbuchLibrary {
        val lab = root.optJSONObject("labels")
        val labels = HoerbuchLabels(
            audioDe = lab?.optString("audioDe").orEmpty().ifBlank { "Echte Stimme: Freiwillige von LibriVox (gemeinfrei)" },
            textDe = lab?.optString("textDe").orEmpty().ifBlank { "Echter Text: Projekt Gutenberg (gemeinfrei)" },
            alignDe = lab?.optString("alignDe").orEmpty().ifBlank { "Satzzeiten automatisch zugeordnet, nicht von Menschen angehört" },
            textNoteDe = lab?.optString("textNoteDe").orEmpty()
        )
        val worksArr = root.optJSONArray("works")
        val works = buildList {
            if (worksArr != null) for (i in 0 until worksArr.length()) {
                val o = worksArr.optJSONObject(i) ?: continue
                runCatching {
                    val librivox = o.getString("librivoxUrl")
                    val text = o.getString("textSource")
                    require(librivox.startsWith("https://") && text.startsWith("https://")) { "source urls must be https" }
                    add(
                        HoerbuchWork(
                            o.getString("id"), o.getString("title"), o.getString("author"), o.optInt("year", 0),
                            o.optString("register"), librivox, text, o.optString("note")
                        )
                    )
                }.onFailure { Log.w(TAG, "Skipping work ${o.optString("id", "?")}: ${it.message}") }
            }
        }
        val workIds = works.map { it.id }.toSet()
        val clipsArr = root.optJSONArray("clips")
        val seen = mutableSetOf<String>()
        val clips = buildList {
            if (clipsArr != null) for (i in 0 until clipsArr.length()) {
                val o = clipsArr.optJSONObject(i) ?: continue
                runCatching {
                    val id = o.getString("id")
                    val workId = o.getString("workId")
                    require(workId in workIds) { "unknown work $workId" }
                    val sArr = o.getJSONArray("sentences")
                    val sentences = (0 until sArr.length()).map { k ->
                        val s = sArr.getJSONObject(k)
                        val text = s.getString("text").trim()
                        require(text.isNotEmpty()) { "empty sentence" }
                        val start = (s.getDouble("start") * 1000).toLong()
                        val end = (s.getDouble("end") * 1000).toLong()
                        require(end > start && start >= 0) { "bad sentence time" }
                        HoerbuchSentence(text, start, end, s.optInt("par", 0))
                    }
                    require(sentences.isNotEmpty()) { "no sentences" }
                    require(sentences.zipWithNext().all { (a, b) -> a.startMs < b.startMs }) { "sentences not in order" }
                    val file = o.getString("audioFile")
                    require(file.endsWith(".mp3") && !file.contains("..")) { "bad audio path" }
                    if (seen.add(id)) {
                        add(
                            HoerbuchClip(
                                id, workId, o.optString("sectionTitle"), o.optString("reader").ifBlank { "unbekannt" },
                                o.optDouble("durationSec", 0.0), file, o.optDouble("matchCoverage", 0.0),
                                o.optInt("words", 0), o.optDouble("avgSentenceWords", 0.0), o.optDouble("rareShare", 0.0), sentences
                            )
                        )
                    }
                    Unit
                }.onFailure { Log.w(TAG, "Skipping clip ${o.optString("id", "?")}: ${it.message}") }
            }
        }
        return HoerbuchLibrary(works, clips, labels)
    }

    /** Index of the sentence being spoken at [positionMs], or the last one that already started; -1 before the first. */
    fun activeSentenceIndex(sentences: List<HoerbuchSentence>, positionMs: Long): Int {
        var idx = -1
        for (i in sentences.indices) {
            if (sentences[i].startMs <= positionMs) idx = i else break
        }
        return idx
    }
}
