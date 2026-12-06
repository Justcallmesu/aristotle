package io.github.justcallmesu.aristotle.data

import io.github.justcallmesu.aristotle.data.chat.ChatDrafts
import io.github.justcallmesu.aristotle.data.stocks.StockAlertStore

/**
 * The start step for what the phone keeps per PC (MP3, red-team M6). It runs on EVERY start, never behind a stored flag,
 * so data an older build wrote after a rollback is moved again on the next start; every step is idempotent and writes
 * its file in one `edit()`.
 *
 * Order: (1) each store moves its legacy keys to the PC active now ([ChatDrafts.migrate], [ConnectionLog.migrate],
 * [StockAlertStore.migrate]); (2) the sweep deletes every per-PC key of a PC that has no `pc.<id>` entry: drafts,
 * `profile.<id>`, `pcname.server.<id>`, `pcname.user.<id>`, `homemode.<id>` (MP4), `pins.<id>.*` (pins and Home views),
 * alert keys, history lines and `used.<id>`. Legacy keys are never
 * swept. The PCs and the active pointer are read from the credentials file's clear-text keys: the Keystore is not
 * opened, so this is cheap enough to run before anything else reads.
 *
 * [settings] holds `profile.<id>`, [pins] holds `pins.<id>.*`; the other files belong to the stores given.
 */
class PcDataMigration(
    private val credentials: KeyValueStore,
    private val settings: KeyValueStore,
    private val pins: KeyValueStore,
    private val drafts: ChatDrafts,
    private val history: ConnectionLog,
    private val alerts: StockAlertStore,
    /** MP4 (Q162): the global Home mode of older builds becomes the active PC's; null: not migrated (tests of MP3). */
    private val homeModes: HomeModes? = null,
) {
    fun run() {
        val keys = credentials.keys()
        val pcIds = keys.filter { it.startsWith(ENTRY_PREFIX) }.map { it.removePrefix(ENTRY_PREFIX) }.toSet()
        // A pointer to an entry that is gone is not an owner: load() repairs it, and the next start migrates.
        val active = credentials.get(ACTIVE_KEY)?.takeIf { it in pcIds }
        drafts.migrate(active)
        history.migrate(active)
        alerts.migrate()
        homeModes?.migrate(active)

        drafts.sweep(pcIds)
        history.sweep(pcIds)
        alerts.sweep(pcIds)
        sweepPrefixed(settings, pcIds, PROFILE_PREFIX, PcNames.SERVER_PREFIX, PcNames.USER_PREFIX, HomeModes.PREFIX)
        sweepPrefixed(pins, pcIds, PINS_PREFIX)
        sweepUsed(keys, pcIds)
    }

    /** `<prefix><pcId>` or `<prefix><pcId>.<anything>` for any of [prefixes], in one write: a pc id holds no `.`. */
    private fun sweepPrefixed(store: KeyValueStore, pcIds: Set<String>, vararg prefixes: String) {
        val gone = store.keys().filter { key ->
            prefixes.any { prefix -> key.startsWith(prefix) && key.removePrefix(prefix).substringBefore('.') !in pcIds }
        }
        if (gone.isNotEmpty()) store.edit(gone.associateWith { null })
    }

    private fun sweepUsed(keys: Set<String>, pcIds: Set<String>) {
        val gone = keys.filter { it.startsWith(USED_PREFIX) && it.removePrefix(USED_PREFIX) !in pcIds }
        if (gone.isNotEmpty()) credentials.edit(gone.associateWith { null })
    }

    private companion object {
        const val ACTIVE_KEY = "active_pc"
        const val ENTRY_PREFIX = "pc."
        const val USED_PREFIX = "used."
        const val PROFILE_PREFIX = "profile."
        const val PINS_PREFIX = "pins."
    }
}
