package com.example.domain.vocabulary

/**
 * 10 Dec 2026 (Andrew, WhatsApp 12:21): new cards prefer practical C1 for normal speech, work and
 * football. Only reliably tagged cards count, read from the bank's own register field
 * "<style> / <domain>": style "umgangssprachlich", or domain Arbeit, Sport or Freizeit. The
 * domain "Alltag" is NOT used: banks 009 and C006-C011 carry it as a bulk default. Not an exam
 * weighting. Vulgar ("derb") cards never count.
 */
object PracticalVocabulary {
    private val DOMAINS = setOf("arbeit", "sport", "freizeit")
    fun isPractical(register: String): Boolean {
        if (register.contains("derb", ignoreCase = true)) return false
        val style = register.substringBefore(" / ").trim()
        val domain = if (register.contains(" / ")) register.substringAfter(" / ").trim() else ""
        return style.equals("umgangssprachlich", ignoreCase = true) || domain.lowercase() in DOMAINS
    }
}
