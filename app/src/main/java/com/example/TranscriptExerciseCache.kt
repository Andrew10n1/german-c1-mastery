package com.example

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * On-device store for transcript-fed exercise sets (items 2+9, 10 Dec 2026). One model call per transcript and
 * prompt version ever: accepted sets are saved as shown and served again without key or network. One small JSON
 * file per transcript under [dir]; nothing here talks to the network. A damaged file is treated as absent.
 */
class TranscriptExerciseCache(private val dir: File) {

    fun load(transcript: String): List<TranscriptExercise>? {
        val file = fileFor(transcript)
        if (!file.isFile) return null
        return try {
            val arr = JSONObject(file.readText()).getJSONArray("exercises")
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val options = o.getJSONArray("options").let { a -> (0 until a.length()).map { a.getString(it) } }
                val answer = o.getInt("answerIndex")
                if (answer !in options.indices) return null
                TranscriptExercise(
                    TranscriptExerciseKind.valueOf(o.getString("kind")),
                    o.getString("question"), options, answer,
                    o.getString("evidence"),
                    if (o.has("target")) o.getString("target") else null
                )
            }
            list.takeIf { it.size >= TranscriptExerciseGenerator.MIN_ACCEPTED_TOTAL }
        } catch (_: Exception) {
            null
        }
    }

    fun save(transcript: String, exercises: List<TranscriptExercise>) {
        if (exercises.size < TranscriptExerciseGenerator.MIN_ACCEPTED_TOTAL) return
        try {
            dir.mkdirs()
            val arr = JSONArray()
            exercises.forEach { e ->
                val o = JSONObject().put("kind", e.kind.name).put("question", e.question)
                    .put("options", JSONArray(e.options)).put("answerIndex", e.answerIndex)
                    .put("evidence", e.evidence)
                e.target?.let { o.put("target", it) }
                arr.put(o)
            }
            val target = fileFor(transcript)
            val tmp = File(dir, target.name + ".tmp")
            tmp.writeText(JSONObject().put("promptId", TranscriptExerciseGenerator.PROMPT_ID).put("exercises", arr).toString())
            if (!tmp.renameTo(target)) { target.delete(); tmp.renameTo(target) }
        } catch (_: Exception) {
            // Saving is a convenience; failing to write must never break the screen.
        }
    }

    private fun fileFor(transcript: String): File {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((TranscriptExerciseGenerator.PROMPT_ID + "\n" + transcript.trim()).toByteArray(Charsets.UTF_8))
        return File(dir, digest.take(16).joinToString("") { "%02x".format(it) } + ".json")
    }
}
