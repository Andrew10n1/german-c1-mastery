package com.example.ai

/**
 * Prompt versioning (Phase 6): every AI prompt the app sends carries a stable
 * id and version, so a response can always be traced back to the exact prompt
 * that produced it and prompts can be iterated without silently changing
 * behaviour. Prompts are registered, not scattered string literals.
 */
data class VersionedPrompt(
    val id: String,
    val version: Int,
    val template: String,
) {
    val promptId: String get() = "$id-v$version"

    /** Substitutes [args] into the template's `{{key}}` placeholders. */
    fun build(args: Map<String, String> = emptyMap()): String =
        args.entries.fold(template) { acc, (key, value) -> acc.replace("{{$key}}", value) }
}

object PromptRegistry {
    private val prompts = mutableMapOf<String, VersionedPrompt>()

    fun register(prompt: VersionedPrompt) {
        require(prompt.version >= 1) { "Prompt version must be >= 1." }
        prompts[prompt.id] = prompt
    }

    fun get(id: String): VersionedPrompt? = prompts[id]

    fun all(): List<VersionedPrompt> = prompts.values.toList()
}
