package com.example.ui

import com.example.domain.engine.SessionLength
import com.example.domain.engine.SessionResumePlanner.StoredProgress

internal enum class SessionPlaceWriteState { Settled, Saving, Failed }

/** Main-thread merge of durable place-keeping reads and the newest write for each plan length. */
internal class SessionPlaceWrites {
    internal data class Ticket(val length: SessionLength, val progress: StoredProgress, val queueSize: Int, val revision: Long)
    private data class Pending(val ticket: Ticket, val failed: Boolean = false)
    private var disk = emptyMap<SessionLength, StoredProgress>()
    private val pending = mutableMapOf<SessionLength, Pending>()
    private var revision = 0L

    val visible: Map<SessionLength, StoredProgress>
        get() = disk + pending.mapValues { it.value.ticket.progress }

    val writeStates: Map<SessionLength, SessionPlaceWriteState>
        get() = pending.mapValues { if (it.value.failed) SessionPlaceWriteState.Failed else SessionPlaceWriteState.Saving }

    fun observe(persisted: Map<SessionLength, StoredProgress>) {
        disk = persisted
        pending.entries.removeAll { (length, value) -> persisted[length] == value.ticket.progress }
    }

    fun stage(length: SessionLength, progress: StoredProgress, queueSize: Int): Ticket? {
        val current = pending[length]
        if (current?.ticket?.progress == progress && !current.failed) return null
        if (current == null && disk[length] == progress) return null
        return Ticket(length, progress, queueSize, ++revision).also { pending[length] = Pending(it) }
    }

    fun owns(ticket: Ticket): Boolean = pending[ticket.length]?.ticket == ticket

    fun fail(ticket: Ticket) {
        if (owns(ticket)) pending[ticket.length] = Pending(ticket, failed = true)
    }

    fun retry(length: SessionLength): Ticket? {
        val current = pending[length]?.takeIf { it.failed }?.ticket ?: return null
        return stage(length, current.progress, current.queueSize)
    }

    /** Invoked under the writer lock before the explicit progress wipe. Queued older tickets become stale. */
    fun abandonPending() { pending.clear() }
}
