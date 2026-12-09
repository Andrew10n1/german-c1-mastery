package com.example.domain.engine

import java.io.File
import java.util.UUID

/** One text the learner added: where it came from is always kept. [url] is null for pasted text. */
data class MySource(
    val id: String,
    val title: String,
    val url: String?,
    val origin: String,
    val addedAt: Long,
    val truncated: Boolean,
    val text: String
) {
    val isPasted: Boolean get() = url == null
}

/**
 * File-backed store for "Meine Quellen" (8 Dec 2026): one file per item in [dir], written atomically (temp file, then rename),
 * at most [MAX_ITEMS] items; a full list refuses a new item instead of silently dropping an old one. Pure JVM, any thread.
 * Header lines are `key=value` (value escaped), a blank line ends the header, the rest of the file is the text.
 */
class MySourceStore(private val dir: File) {
    sealed interface AddResult {
        data class Added(val source: MySource) : AddResult
        data object Full : AddResult
        data class Failed(val reason: String) : AddResult
    }

    fun list(): List<MySource> = synchronized(lockFor(dir)) {
        (dir.listFiles { f -> f.isFile && f.name.endsWith(EXT) } ?: emptyArray())
            .mapNotNull { read(it) }.sortedByDescending { it.addedAt }
    }

    fun get(id: String): MySource? = synchronized(lockFor(dir)) { if (!safeId(id)) null else read(File(dir, id + EXT)) }

    fun add(
        title: String, url: String?, origin: String, text: String, truncated: Boolean,
        now: Long = System.currentTimeMillis()
    ): AddResult = synchronized(lockFor(dir)) {
        try {
            dir.mkdirs()
            val existing = dir.listFiles { f -> f.isFile && f.name.endsWith(EXT) }?.size ?: 0
            if (existing >= MAX_ITEMS) return AddResult.Full
            val item = MySource(
                UUID.randomUUID().toString().replace("-", "").take(16), title.take(200), url, origin.take(200),
                now, truncated, text.take(MySourceText.MAX_CHARS)
            )
            writeAtomic(File(dir, item.id + EXT), encode(item))
            AddResult.Added(item)
        } catch (e: Exception) {
            AddResult.Failed(e.message ?: e.javaClass.simpleName)
        }
    }

    fun delete(id: String): Boolean = synchronized(lockFor(dir)) {
        if (!safeId(id)) return false
        val f = File(dir, id + EXT)
        f.exists() && f.delete()
    }

    private fun read(f: File): MySource? = try {
        decode(f.nameWithoutExtension, f.readText(Charsets.UTF_8))
    } catch (e: Exception) { null }

    private fun writeAtomic(f: File, text: String) {
        val tmp = File(f.parentFile, f.name + ".tmp")
        tmp.writeText(text, Charsets.UTF_8)
        if (!tmp.renameTo(f)) { f.writeText(text, Charsets.UTF_8); tmp.delete() }
    }

    companion object {
        const val MAX_ITEMS = 30
        private const val EXT = ".src"
        private const val MAGIC = "sonare-source-1"
        private val locks = HashMap<String, Any>()
        private fun lockFor(dir: File): Any = synchronized(locks) { locks.getOrPut(dir.absolutePath) { Any() } }
        private fun safeId(id: String) = id.isNotEmpty() && id.length <= 32 && id.all { it.isLetterOrDigit() }

        private fun esc(s: String) = s.replace("\\", "\\\\").replace("\n", "\\n").replace("\r", "")
        private fun unesc(s: String): String {
            val sb = StringBuilder()
            var i = 0
            while (i < s.length) {
                val c = s[i]
                if (c == '\\' && i + 1 < s.length) {
                    sb.append(if (s[i + 1] == 'n') '\n' else s[i + 1]); i += 2
                } else { sb.append(c); i++ }
            }
            return sb.toString()
        }

        internal fun encode(m: MySource): String = buildString {
            append(MAGIC).append('\n')
            append("title=").append(esc(m.title)).append('\n')
            append("url=").append(esc(m.url ?: "")).append('\n')
            append("origin=").append(esc(m.origin)).append('\n')
            append("added=").append(m.addedAt).append('\n')
            append("truncated=").append(if (m.truncated) 1 else 0).append('\n')
            append('\n')
            append(m.text)
        }

        internal fun decode(id: String, raw: String): MySource? {
            val sep = raw.indexOf("\n\n")
            if (sep < 0) return null
            val head = raw.substring(0, sep).lines()
            if (head.firstOrNull() != MAGIC) return null
            val map = head.drop(1).mapNotNull { l ->
                l.indexOf('=').takeIf { it > 0 }?.let { l.substring(0, it) to l.substring(it + 1) }
            }.toMap()
            val text = raw.substring(sep + 2)
            if (text.isBlank()) return null
            return MySource(
                id = id,
                title = unesc(map["title"] ?: return null),
                url = unesc(map["url"].orEmpty()).ifBlank { null },
                origin = unesc(map["origin"] ?: return null),
                addedAt = map["added"]?.toLongOrNull() ?: return null,
                truncated = map["truncated"] == "1",
                text = text
            )
        }
    }
}
