package io.github.justcallmesu.aristotle.data.chat

import io.github.justcallmesu.aristotle.data.KeyValueStore
import java.time.Instant

/**
 * What the user typed but did not send, per PC and session (T13, MP3). Kept on this phone only, in its own preferences file
 * (excluded from every backup by `backup_rules.xml` and `data_extraction_rules.xml`), and never sent to the PC. An empty draft is removed, so
 * the file holds only the sessions with words waiting.
 *
 * Keys: `pcdraft:<pcId>:<sessionId>` and `pcdraft_time:<pcId>:<sessionId>` (a pc id never holds `:`). The keys of builds
 * before MP3 (`draft:<sessionId>`, `draft_time:<sessionId>`) belong to the PC that was active: [migrate] moves them at start,
 * and the first read or write does it too when the start step has not (under the same lock, so a draft typed before the
 * move is never overwritten by it). No flag is stored: every start looks for legacy keys again, so an older build that
 * wrote some after a rollback is migrated on the next start.
 */
class ChatDrafts(private val store: KeyValueStore, private val clock: () -> Instant = { Instant.now() }) {
    private val lock = Any()
    private var migrated = false

    fun get(pcId: String, sessionId: String): String = synchronized(lock) {
        ensureMigrated(pcId)
        store.get(key(pcId, sessionId)).orEmpty()
    }

    fun put(pcId: String, sessionId: String, text: String) = synchronized(lock) {
        ensureMigrated(pcId)
        if (text.isEmpty()) {
            store.remove(key(pcId, sessionId))
            store.remove(timestampKey(pcId, sessionId))
        } else {
            store.put(key(pcId, sessionId), text)
            store.put(timestampKey(pcId, sessionId), clock().toEpochMilli().toString())
        }
    }

    /** Prunes drafts of every PC untouched for 30 days or more, regardless of session list membership. */
    fun prune() = synchronized(lock) {
        val now = clock()
        val thirtyDaysAgo = now.minusSeconds(30L * 24 * 60 * 60)
        store.keys().filter { it.startsWith(PREFIX) }.forEach { draftKey ->
            val timestampKey = TIMESTAMP_PREFIX + draftKey.removePrefix(PREFIX)
            val timestamp = store.get(timestampKey)?.toLongOrNull()
                ?.let { Instant.ofEpochMilli(it) }
                ?: return@forEach // No timestamp, keep it (shouldn't happen, but be safe)
            if (timestamp.isBefore(thirtyDaysAgo)) {
                store.remove(draftKey)
                store.remove(timestampKey)
            }
        }
    }

    /**
     * Unpair (TS1, Q152): [pcId]'s drafts and their timestamps go, in one write; the other PCs' drafts stay. [durable]: on
     * disk before it returns (TS1b: before the credentials go; call it off the main thread).
     */
    fun clear(pcId: String, durable: Boolean = false) = synchronized(lock) {
        ensureMigrated(pcId)
        val keys = store.keys().filter { it.startsWith(PREFIX + pcId + SEP) || it.startsWith(TIMESTAMP_PREFIX + pcId + SEP) }
        store.edit(keys.associateWith { null }, durable)
    }

    /**
     * Re-pair (Q153, MP3b): [from]'s drafts are copied to [to] with their times, in ONE write ([durable]: on disk before it
     * returns); [from]'s stay until [clear]. When [to] already holds a draft for a session, the newer time wins (a tie
     * keeps the one [to] holds).
     */
    fun copy(from: String, to: String, durable: Boolean = false) = synchronized(lock) {
        ensureMigrated(from)
        if (from == to) return@synchronized
        val changes = linkedMapOf<String, String?>()
        store.keys().filter { it.startsWith(PREFIX + from + SEP) }.forEach { draftKey ->
            val sessionId = draftKey.removePrefix(PREFIX + from + SEP)
            val text = store.get(draftKey)?.takeIf { it.isNotEmpty() } ?: return@forEach
            val time = store.get(timestampKey(from, sessionId))?.toLongOrNull() ?: clock().toEpochMilli()
            val heldTime = store.get(timestampKey(to, sessionId))?.toLongOrNull()
            val heldNewer = store.get(key(to, sessionId)) != null && (heldTime ?: Long.MIN_VALUE) >= time
            if (heldNewer) return@forEach
            changes[key(to, sessionId)] = text
            changes[timestampKey(to, sessionId)] = time.toString()
        }
        if (changes.isNotEmpty()) store.edit(changes, durable)
    }

    /**
     * The start step: the keys of builds before MP3 move to [pcId], the PC active now, in ONE write; running it again
     * changes nothing. A legacy draft without a time gets the time now; when the PC already holds a draft for the same
     * session, the newer one wins. null (no active PC): nothing moves, the first access with a PC does it.
     */
    fun migrate(pcId: String?) = synchronized(lock) {
        if (pcId == null) return@synchronized
        migrated = true
        migrateLocked(pcId)
    }

    /** Start step, after [migrate]: the drafts of a PC that is not in [pcIds] go, in one write. Legacy keys stay. */
    fun sweep(pcIds: Set<String>) = synchronized(lock) {
        val gone = store.keys().filter { key ->
            val owner = ownerOf(key) ?: return@filter false
            owner !in pcIds
        }
        if (gone.isNotEmpty()) store.edit(gone.associateWith { null })
    }

    private fun ensureMigrated(pcId: String) {
        if (migrated) return
        migrated = true
        migrateLocked(pcId)
    }

    private fun migrateLocked(pcId: String) {
        val keys = store.keys()
        val legacy = keys.filter { it.startsWith(LEGACY_PREFIX) }
        val lonelyTimes = keys.filter { it.startsWith(LEGACY_TIMESTAMP_PREFIX) && LEGACY_PREFIX + it.removePrefix(LEGACY_TIMESTAMP_PREFIX) !in keys }
        if (legacy.isEmpty() && lonelyTimes.isEmpty()) return
        val changes = linkedMapOf<String, String?>()
        legacy.forEach { legacyKey ->
            val sessionId = legacyKey.removePrefix(LEGACY_PREFIX)
            val legacyTimeKey = LEGACY_TIMESTAMP_PREFIX + sessionId
            val text = store.get(legacyKey)
            val stampedTime = store.get(legacyTimeKey)?.toLongOrNull()
            val legacyTime = stampedTime ?: clock().toEpochMilli()
            val heldTime = store.get(timestampKey(pcId, sessionId))?.toLongOrNull()
            // A legacy draft with no time of its own never beats a draft the PC already holds.
            val held = store.get(key(pcId, sessionId)) != null
            val heldNewer = held && (stampedTime == null || (heldTime != null && heldTime >= legacyTime))
            if (!text.isNullOrEmpty() && !heldNewer) {
                changes[key(pcId, sessionId)] = text
                changes[timestampKey(pcId, sessionId)] = legacyTime.toString()
            }
            changes[legacyKey] = null
            changes[legacyTimeKey] = null
        }
        lonelyTimes.forEach { changes[it] = null }
        store.edit(changes)
    }

    /** The pc id in a `pcdraft:` or `pcdraft_time:` key; null for any other key. */
    private fun ownerOf(key: String): String? {
        val rest = when {
            key.startsWith(PREFIX) -> key.removePrefix(PREFIX)
            key.startsWith(TIMESTAMP_PREFIX) -> key.removePrefix(TIMESTAMP_PREFIX)
            else -> return null
        }
        return rest.substringBefore(SEP)
    }

    private fun key(pcId: String, sessionId: String) = "$PREFIX$pcId$SEP$sessionId"
    private fun timestampKey(pcId: String, sessionId: String) = "$TIMESTAMP_PREFIX$pcId$SEP$sessionId"

    private companion object {
        const val PREFIX = "pcdraft:"
        const val TIMESTAMP_PREFIX = "pcdraft_time:"
        const val LEGACY_PREFIX = "draft:"
        const val LEGACY_TIMESTAMP_PREFIX = "draft_time:"
        const val SEP = ":"
    }
}
