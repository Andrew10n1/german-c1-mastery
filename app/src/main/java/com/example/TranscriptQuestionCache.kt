package com.example

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * On-device store for "Fragen zum Gespräch" (8 Dec 2026). A transcript costs one model call ever: the accepted questions are
 * saved as they were shown (already evidence-checked and shuffled) and served again without a key or network. Storage is one
 * small JSON file per transcript under [dir]; nothing here talks to the network and nothing leaves the device.
 * The cache key covers the transcript text and the prompt version, so a changed transcript or prompt asks again.
 */
class TranscriptQuestionCache(private val dir: File) {

    fun load(transcript: String): List<TranscriptQuestion>? {
        val file = fileFor(transcript)
        if (!file.isFile) return null
        return try {
            val arr = JSONObject(file.readText()).getJSONArray("questions")
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val options = o.getJSONArray("options").let { a -> (0 until a.length()).map { a.getString(it) } }
                val answer = o.getInt("answerIndex")
                if (answer !in options.indices) return null
                TranscriptQuestion(o.getString("question"), options, answer, o.getString("evidence"))
            }
            list.takeIf { it.size >= TranscriptQuestionGenerator.MIN_ACCEPTED }
        } catch (_: Exception) {
            null // a damaged file is treated as absent and will be overwritten by the next successful call
        }
    }

    fun save(transcript: String, questions: List<TranscriptQuestion>) {
        if (questions.size < TranscriptQuestionGenerator.MIN_ACCEPTED) return
        try {
            dir.mkdirs()
            val arr = JSONArray()
            questions.forEach { q ->
                arr.put(JSONObject().put("question", q.question).put("options", JSONArray(q.options))
                    .put("answerIndex", q.answerIndex).put("evidence", q.evidence))
            }
            val target = fileFor(transcript)
            val tmp = File(dir, target.name + ".tmp")
            tmp.writeText(JSONObject().put("promptId", TranscriptQuestionGenerator.PROMPT_ID).put("questions", arr).toString())
            if (!tmp.renameTo(target)) { target.delete(); tmp.renameTo(target) }
        } catch (_: Exception) {
            // Saving is a convenience; failing to write must never break the screen.
        }
    }

    private fun fileFor(transcript: String): File {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((TranscriptQuestionGenerator.PROMPT_ID + "\n" + transcript.trim()).toByteArray(Charsets.UTF_8))
        return File(dir, digest.take(16).joinToString("") { "%02x".format(it) } + ".json")
    }
}
