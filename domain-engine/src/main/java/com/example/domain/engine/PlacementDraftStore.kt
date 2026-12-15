package com.example.domain.engine

import java.io.File

/**
 * Persistent draft of an unfinished placement or check-in (15 Dec 2026, integrator requirement): the encoded
 * [PlacementCat.State] PLUS the "Ohne Sprechen-Bewertung" skip flag, so a cold app restart resumes the same run
 * with the same skip decision. Before this store the draft lived only in view-model memory (same process) and
 * rememberSaveable (process death with saved state), and the skip flag only there — a cold restart silently
 * forgot both.
 *
 * File: `filesDir/progress/placement_draft.tsv`, one line per run kind, rewritten on every change:
 * `kind, version(1), skipSpeaking(0/1), encodedState` (empty encodedState = no draft for that kind). Same folder
 * and backup scope as the placement response log (removed by "Alle Lerndaten löschen"). Every call is guarded:
 * a broken or half-written file reads as "no draft", never breaks a placement.
 */
class PlacementDraftStore(private val dir: File) {
    private val file get() = File(dir, FILE_NAME)

    enum class Kind(val code: String) { PLACEMENT("placement"), CHECK_IN("checkin") }

    data class Draft(val encodedState: String, val skipSpeaking: Boolean)

    /** The draft for [kind], or null when none is stored or the file is unreadable. */
    fun load(kind: Kind): Draft? = synchronized(lockFor(dir)) {
        runCatching {
            if (!file.exists()) return@runCatching null
            file.readLines().firstNotNullOfOrNull { line ->
                val p = line.split('\t')
                if (p.size != 4 || p[0] != kind.code || p[1] != VERSION) null
                else if (p[3].isBlank()) null
                else Draft(p[3], p[2] == "1")
            }
        }.getOrNull()
    }

    /** Store (or with null clear) the draft for [kind]; the other kind's draft is preserved. */
    fun save(kind: Kind, draft: Draft?) {
        synchronized(lockFor(dir)) {
            runCatching {
                dir.mkdirs()
                val kept = runCatching {
                    if (!file.exists()) emptyList() else file.readLines().filter { !it.startsWith(kind.code + "\t") }
                }.getOrDefault(emptyList())
                val line = draft?.let { "${kind.code}\t$VERSION\t${if (it.skipSpeaking) 1 else 0}\t${it.encodedState}" }
                file.writeText((kept + listOfNotNull(line)).joinToString("\n", postfix = if (kept.isNotEmpty() || line != null) "\n" else ""))
            }
        }
    }

    fun clear(kind: Kind) = save(kind, null)

    companion object {
        const val FILE_NAME = "placement_draft.tsv"
        private const val VERSION = "1"
        private val locks = HashMap<String, Any>()
        private fun lockFor(dir: File): Any = synchronized(locks) { locks.getOrPut(dir.absolutePath) { Any() } }
    }
}
