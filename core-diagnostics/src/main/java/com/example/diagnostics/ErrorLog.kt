package com.example.diagnostics

import java.io.File

/**
 * Tiny bounded ring buffer for caught (non-fatal) errors. Local only.
 *
 * Privacy: only the tag, a short fixed "what" label supplied by the call site, the exception
 * CLASS NAME and its first app frame are kept. The exception message is NEVER stored, because
 * messages can carry learner text or URLs with keys.
 */
object ErrorLog {
    const val MAX_ENTRIES = 50
    private const val MAX_LINE = 200
    private const val FILE_NAME = "errors.log"

    private val lock = Any()
    private val ring = ArrayDeque<String>()
    private var file: File? = null

    /** Loads previous lines and enables persistence. Safe to call more than once. */
    fun install(dir: File) {
        synchronized(lock) {
            val f = File(dir, FILE_NAME)
            file = f
            runCatching {
                dir.mkdirs()
                val old = if (f.exists()) f.readLines() else emptyList()
                if (ring.isEmpty()) old.takeLast(MAX_ENTRIES).forEach { ring.addLast(it) }
            }
        }
    }

    fun record(tag: String, what: String, error: Throwable?, now: Long = System.currentTimeMillis()) {
        runCatching {
            val line = format(tag, what, error, now)
            synchronized(lock) {
                ring.addLast(line)
                while (ring.size > MAX_ENTRIES) ring.removeFirst()
                file?.let { f -> runCatching { f.writeText(ring.joinToString("\n") + "\n") } }
            }
        }
    }

    fun lines(): List<String> = synchronized(lock) { ring.toList() }

    fun clear() {
        synchronized(lock) {
            ring.clear()
            file?.let { runCatching { it.delete() } }
        }
    }

    internal fun format(tag: String, what: String, error: Throwable?, now: Long): String {
        val where = error?.let { e ->
            val frame = e.stackTrace.firstOrNull { it.className.startsWith("com.example") } ?: e.stackTrace.firstOrNull()
            e.javaClass.name + (frame?.let { " @ ${it.className}.${it.methodName}:${it.lineNumber}" } ?: "")
        }
        val text = "$now $tag: $what" + (where?.let { " [$it]" } ?: "")
        return text.replace('\n', ' ').replace('\r', ' ').take(MAX_LINE)
    }
}
