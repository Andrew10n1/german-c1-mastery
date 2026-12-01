package com.example.domain.engine

/**
 * Off-script replies in coaching-track roleplays (spec: quick replies +
 * free-answer): after the pre-written quick replies, the learner can answer
 * in their own words. This policy checks that free reply deterministically —
 * length, direct address in the register the interlocutor relationship
 * demands, sentence clarity and whether the reply just echoes a scripted
 * quick reply. Deterministic text analysis: an estimate, never a CEFR grade.
 */
object BranchReplyPolicy {

    data class ReplyFeedback(
        val lengthOk: Boolean,
        val addressesPartner: Boolean,
        val registerOk: Boolean,
        /** False when one sentence is so long the partner loses the thread. */
        val clarityOk: Boolean,
        /** True when the "own" reply is just a scripted quick reply recopied. */
        val echoesScript: Boolean,
        val isEstimate: Boolean = true,
        val noteDe: String
    ) {
        val passed: Boolean
            get() = lengthOk && addressesPartner && registerOk && clarityOk && !echoesScript
    }

    private val FORMAL_ADDRESS = Regex("\\b(Sie\\b|Ihnen\\b|Ihre[mn]?\\b|sehr geehrt|Guten (Tag|Morgen|Abend))")
    private val INFORMAL_ADDRESS = Regex("\\b(du\\b|dir\\b|dich\\b|dein|deine|deinen|Hallo\\b|Hi\\b|Moin\\b)", RegexOption.IGNORE_CASE)

    /** One sentence with more words than this reads as a Schachtelsatz. */
    private const val MAX_SENTENCE_WORDS = 28

    private fun normalize(text: String): List<String> =
        text.lowercase().filter { it.isLetterOrDigit() || it.isWhitespace() }.split(Regex("\\s+")).filter { it.isNotBlank() }

    fun evaluate(
        reply: String,
        partnerName: String,
        formalRegister: Boolean,
        scriptedReplies: List<String>
    ): ReplyFeedback {
        val words = reply.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val lengthOk = words.size >= 4
        val lowered = reply.lowercase()
        val partnerFirst = partnerName.substringBefore(' ').lowercase().filter { it.isLetter() }
        val addresses = if (formalRegister) {
            FORMAL_ADDRESS.containsMatchIn(reply) ||
                (partnerFirst.length > 2 && lowered.contains(partnerFirst))
        } else {
            INFORMAL_ADDRESS.containsMatchIn(reply) ||
                (partnerFirst.length > 2 && lowered.contains(partnerFirst))
        }
        val registerOk = if (formalRegister) {
            FORMAL_ADDRESS.containsMatchIn(reply) || !INFORMAL_ADDRESS.containsMatchIn(reply)
        } else {
            !FORMAL_ADDRESS.containsMatchIn(reply) || INFORMAL_ADDRESS.containsMatchIn(reply)
        }
        val clarityOk = reply.split(Regex("[.!?]+\\s*")).filter { it.isNotBlank() }
            .all { it.trim().split(Regex("\\s+")).size <= MAX_SENTENCE_WORDS }
        val replyTokens = normalize(reply).toSet()
        val echoesScript = scriptedReplies.any { script ->
            val scriptTokens = normalize(script)
            scriptTokens.size >= 4 && scriptTokens.count { it in replyTokens } * 100 / scriptTokens.size >= 80
        }
        val note = when {
            words.isEmpty() ->
                "Antworte in eigenen Worten – schreib oder sprich deine Antwort."
            !lengthOk ->
                "Antworte mit mindestens vier Wörtern, damit ein Gespräch entsteht."
            echoesScript ->
                "Das ist eine der vorgeschlagenen Antworten. Formuliere die Situation jetzt in eigenen Worten."
            !addresses ->
                if (formalRegister) "Sprich ${partnerName.ifBlank { "dein Gegenüber" }} direkt mit „Sie“ an."
                else "Sprich ${partnerName.ifBlank { "dein Gegenüber" }} direkt an („du/Hallo …“)."
            !registerOk ->
                if (formalRegister) "Bleib in dieser Situation beim förmlichen „Sie“ – kein „du“."
                else "Die Situation ist locker: „du“ und ein freundlicher Ton passen besser als das förmliche „Sie“."
            !clarityOk ->
                "Verkürze die Sätze: Ein Gedanke pro Satz, sonst verliert das Gespräch den Faden."
            else -> "Eigene Antwort im passenden Register – so läuft das Gespräch weiter."
        }
        return ReplyFeedback(
            lengthOk = lengthOk,
            addressesPartner = addresses,
            registerOk = registerOk,
            clarityOk = clarityOk,
            echoesScript = echoesScript,
            noteDe = note
        )
    }
}
