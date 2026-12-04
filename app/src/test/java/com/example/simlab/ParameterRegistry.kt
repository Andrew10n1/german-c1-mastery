package com.example.simlab

/**
 * SHSVL parameter registry v0. Every simulation parameter is declared here with its source and
 * confidence. Nothing here is calibrated on human Sonare data. [Evidence] says how far each value
 * can be trusted. Simulated results are MODELLED outcomes, never human evidence.
 */
enum class Evidence { LITERATURE_PRIOR, ENGINEERING_ASSUMPTION, SIMULATED_CALIBRATION, HUMAN_CALIBRATION }

enum class Confidence { LOW, MEDIUM, HIGH }

data class Param(
    val name: String,
    val value: String,
    val evidence: Evidence,
    val confidence: Confidence,
    val source: String,
    val justification: String,
    val calibrationMethod: String,
    val sensitivity: String
)

object ParameterRegistry {
    val all: List<Param> = listOf(
        Param("true_memory.tau0_days", "lognormal(median 7.2 days = 5-day half-life, sigma 0.5) x learner.memory_rate", Evidence.ENGINEERING_ASSUMPTION, Confidence.LOW,
            "sim lane notes: new-word half-life about 5 days; Duolingo replication data flat recall 91 to 88 percent (doi 10.7910/DVN/N8XJME, citation only)",
            "Ground-truth memory uses a different functional form than Sonare's scheduler so the scheduler is not graded against itself.",
            "none yet", "varied through learner heterogeneity; one-at-a-time sweep planned"),
        Param("true_memory.spacing_gain", "tau *= 1 + 1.6*(1.15 - p_recall) on success", Evidence.LITERATURE_PRIOR, Confidence.MEDIUM,
            "Cepeda 2006 spacing; Rowland 2014 testing effect g=0.50 (direction and rough size only)",
            "Retrieval at lower recall probability yields more durable memory (desirable difficulty).",
            "none yet", "sweep 0.8x to 1.2x planned"),
        Param("true_memory.lapse_factor", "tau *= 0.4 on failure, floor tau0/2", Evidence.ENGINEERING_ASSUMPTION, Confidence.LOW,
            "assumption", "Failed retrieval partly resets the trace.", "none", "sweep planned"),
        Param("true_memory.recall_guess_floor", "0.02", Evidence.ENGINEERING_ASSUMPTION, Confidence.MEDIUM,
            "typed recall item, near-zero guessing", "Productive recall is rarely guessed right.", "none", "negligible"),
        Param("review.seconds_per_review", "12", Evidence.ENGINEERING_ASSUMPTION, Confidence.LOW,
            "assumption", "Flashcard review pace; converts minutes into review count.", "none", "sweep 8 to 20 s planned"),
        Param("review.new_per_day", "10", Evidence.ENGINEERING_ASSUMPTION, Confidence.LOW,
            "assumption", "New cards introduced per active day.", "none", "sweep planned"),
        Param("learner.capacity_minutes", "lognormal(median 28, sd 0.5) clipped 8..90 (SRS share of time 35 percent)", Evidence.ENGINEERING_ASSUMPTION, Confidence.LOW,
            "sim lane wide-population notes", "Spread of daily study time.", "none", "high"),
        Param("learner.attendance", "Beta(5,2) shifted by archetype", Evidence.ENGINEERING_ASSUMPTION, Confidence.LOW,
            "sim lane wide-population notes", "Probability of studying on a given day.", "none", "high"),
        Param("learner.quit_hazard_per_day", "0.004 * exp(-5*(motivation-0.5)) + frustration term", Evidence.ENGINEERING_ASSUMPTION, Confidence.LOW,
            "sim lane notes 0.0015 to 0.01/day; Duolingo streak blog gives direction only", "Abandonment.", "none", "high"),
        Param("learner.self_grade_noise", "overconfidence flips fail to Hard with prob up to 0.35", Evidence.ENGINEERING_ASSUMPTION, Confidence.LOW,
            "assumption", "Self-graded flashcards are noisy.", "none", "medium"),
        Param("test.delayed_days", "7", Evidence.ENGINEERING_ASSUMPTION, Confidence.MEDIUM,
            "common retention test interval", "Held-out delayed recall after no study.", "none", "n/a"),
        Param("reminder.base_lift", "attendance +0.10 if reminder delivered while learner awake, decays exp(-0.02*day)", Evidence.ENGINEERING_ASSUMPTION, Confidence.LOW,
            "sim lane priors: reminder fatigue 0.4 to 2.5; Duolingo streak/reminder blogs give direction only", "Delivery hour comes from real NotificationPreferences code; the behavioural response is assumed.", "none", "high"),
        Param("learner.chronotype", "wake ~ N(7.5,1.0) clipped 5..10, sleep ~ N(23,1.2) clipped 20.5..26", Evidence.ENGINEERING_ASSUMPTION, Confidence.LOW,
            "assumption", "Decides whether a reminder is seen.", "none", "medium"),
        Param("feature.daily_appointment_lift", "attendance +0.08*exp(-0.02*day)", Evidence.LITERATURE_PRIOR, Confidence.LOW,
            "Gollwitzer & Sheeran 2006 (d=.65 on goal attainment, not language apps): direction only", "Size is an assumption.", "none", "high"),
        Param("feature.commit_slot_lift", "attendance +0.12*exp(-0.01*day)", Evidence.LITERATURE_PRIOR, Confidence.LOW,
            "Gollwitzer & Sheeran 2006: direction only", "Size is an assumption.", "none", "high"),
        Param("feature.micro_session_prob", "0.30*(0.5+motivation) on a would-be skip day", Evidence.ENGINEERING_ASSUMPTION, Confidence.LOW,
            "assumption", "5-minute minimum session.", "none", "high"),
        Param("dynamics.streak_pull_pain", "pull +0.06*min(streak,14)/14 attendance; pain -0.15*min(streak,14)/14 motivation on break", Evidence.ENGINEERING_ASSUMPTION, Confidence.LOW,
            "sim lane priors", "Direction only.", "none", "high"),
        Param("policy.forgotten_floor", "recall below this is served last; default 0.4; study sweeps 0 to 0.9", Evidence.ENGINEERING_ASSUMPTION, Confidence.MEDIUM,
            "design study", "Policy knob under test.", "none", "n/a"),
        Param("study.fixed_minutes", "SRS minutes per active day when set (5, 10, 15, 30)", Evidence.ENGINEERING_ASSUMPTION, Confidence.HIGH,
            "design", "Low-time study control.", "none", "n/a"),
        Param("study.blackout", "forced absence of 3, 7, 14, 30 days starting day 20; no new cards for N days after return", Evidence.ENGINEERING_ASSUMPTION, Confidence.HIGH,
            "design", "Comeback study control.", "none", "n/a"),
        Param("true_memory.fail_factor_gain_slope", "robustness grid: failFactor 0.2/0.4/0.7/0.9 x gainSlope 0.8/1.6/2.4 (defaults 0.4, 1.6)", Evidence.ENGINEERING_ASSUMPTION, Confidence.LOW,
            "assumption", "Floor result holds at 10 min/day across the grid; 30 min depends on it.", "none", "high"),
        Param("skills.dose_response", "daily gain = 0.02*(1-level)*(1-exp(-skill_minutes/8)); transfer 0.15 READING<->VOCAB, LISTENING<->SPEAKING, WRITING<->GRAMMAR; decay 0.15 percent/day", Evidence.ENGINEERING_ASSUMPTION, Confidence.LOW,
            "assumption", "Plateau point is set by the 8-minute constant, not found.", "none", "high"),
        Param("skills.phase_to_skill_map", "INPUT->reading, LISTEN->listening, PRODUCE->speaking/writing (profile split), LANGUAGE->grammar+vocab, REFINE->writing+grammar, RETAIN->vocab, DISCOVER->reading+listening", Evidence.ENGINEERING_ASSUMPTION, Confidence.LOW,
            "assumption", "Used to turn real planner phase budgets into skill minutes.", "none", "high"),
        Param("placement.response_model", "P(correct)=0.25+0.75*logistic((mastery-20*tier)/12)", Evidence.ENGINEERING_ASSUMPTION, Confidence.LOW,
            "assumption using the engine's own tier scale", "Used to test PlacementEngine accuracy.", "none", "high"),
        Param("sonare.srs", "PsychometricMathEngine.computeCustomSrs* (production, default scheduler)", Evidence.ENGINEERING_ASSUMPTION, Confidence.HIGH,
            "repo source; FSRS rollout flag is 0 percent so this is what users get", "Executed as-is through adapter.", "n/a", "n/a")
    )
}
