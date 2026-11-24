package com.example.domain.engine

/**
 * ActivityController owns session-lifecycle side effects that previously
 * lived inside SessionPlayerScreen: stopping audio on back/exit, handling
 * the back button, and concluding the stint.
 *
 * It is a plain Kotlin interface so the UI can provide its own implementation
 * (e.g. calling onExitToHome, stopping audio controllers) without the
 * controller knowing about Compose or Android types.
 */
interface ActivityController {
    fun onExitToHome()
    fun stopAudio()
    fun onConcludeStint(completedCount: Int, sessionStartedAtMs: Long, dailyGoalMinutes: Int)
    fun onBeatNavigated(beatId: String)
}
