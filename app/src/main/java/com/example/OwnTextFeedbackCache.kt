package com.example

import java.io.File
import java.security.MessageDigest

/**
 * On-device store for "KI-Einschätzung" of the learner's own text (8 Dec 2026): one small file per text hash holding the
 * raw model reply that passed [OwnTextFeedback.parse]. On load the reply is validated again against the text, so a damaged
 * or tampered file is treated as absent. A limit or outage after a successful call therefore never loses the result.
 */
class OwnTextFeedbackCache(private val dir: File) {

    fun load(text: String): OwnTextAssessment? {
        val file = fileFor(text)
        if (!file.isFile) return null
        return try { OwnTextFeedback.parse(file.readText(), text) } catch (_: Exception) { null }
    }

    /** Stores [rawReply] only when it validates against [text]; returns whether it was saved. */
    fun save(text: String, rawReply: String): Boolean {
        if (OwnTextFeedback.parse(rawReply, text) == null) return false
        return try {
            dir.mkdirs()
            val target = fileFor(text)
            val tmp = File(dir, target.name + ".tmp")
            tmp.writeText(rawReply)
            if (!tmp.renameTo(target)) { target.delete(); tmp.renameTo(target) }
            true
        } catch (_: Exception) { false }
    }

    internal fun fileFor(text: String): File {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((OwnTextFeedback.PROMPT_ID + "\n" + OwnTextFeedback.fold(text)).toByteArray(Charsets.UTF_8))
        return File(dir, digest.take(16).joinToString("") { "%02x".format(it) } + ".json")
    }
}
