package com.example.domain.model

object LearnerProfileDefaults {
    const val NEUTRAL = "No personal learner profile provided; personal background is unspecified."
    const val MAX_LENGTH = 500

    fun normalize(value: String?): String {
        val normalized = value.orEmpty().trim()
        require(normalized.length <= MAX_LENGTH) {
            "Learner context must be $MAX_LENGTH characters or fewer."
        }
        return normalized.ifBlank { NEUTRAL }
    }
}
