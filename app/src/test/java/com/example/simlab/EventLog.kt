package com.example.simlab

/** Versioned event schema. Bump [VERSION] on any field change. Simulated truth and Sonare estimates are separate fields. */
object EventSchema {
    const val VERSION = "shsvl.event.v1"
    val REQUIRED_KEYS = listOf(
        "schema_version", "experiment_id", "arm", "seed", "learner_id", "day", "seq", "event_type",
        "item_id", "sim_true_p_before", "sonare_est_r_before", "action_grade", "correct",
        "response_time_ms", "hint_used", "feedback", "sonare_next_interval_days", "sonare_stability_after",
        "sim_true_p_after", "sim_motivation", "sim_frustration"
    )
}

/** Minimal JSONL writer with no dependencies (flat objects only). */
class EventLog {
    val lines = ArrayList<String>()
    fun add(fields: List<Pair<String, Any?>>) { lines.add(toJson(fields)) }
    companion object {
        fun toJson(fields: List<Pair<String, Any?>>): String =
            fields.joinToString(prefix = "{", postfix = "}", separator = ",") { (k, v) ->
                "\"$k\":" + when (v) {
                    null -> "null"
                    is Number -> if (v is Double || v is Float) "%.6f".format(java.util.Locale.ROOT, v.toDouble()) else v.toString()
                    is Boolean -> v.toString()
                    else -> "\"" + v.toString().replace("\\", "\\\\").replace("\"", "\\\"") + "\""
                }
            }
        /** Parses the flat objects written above. Strict enough for schema validation tests. */
        fun parse(line: String): Map<String, String> {
            val out = LinkedHashMap<String, String>()
            val body = line.trim().removePrefix("{").removeSuffix("}")
            val re = Regex("\"([a-z_0-9]+)\":(\"(?:[^\"\\\\]|\\\\.)*\"|[^,]*)")
            for (m in re.findAll(body)) out[m.groupValues[1]] = m.groupValues[2].trim('"')
            return out
        }
    }
}
