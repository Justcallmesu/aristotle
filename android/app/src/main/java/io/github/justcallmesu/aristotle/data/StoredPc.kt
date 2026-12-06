package io.github.justcallmesu.aristotle.data

/**
 * One stored PC as the PC list shows it: read from the entry's clear-text fields and the `used.<pcId>` key only, so
 * listing never opens the Keystore (MP2). [fingerprint] is null for an entry from a build that stored no pin (it can
 * only be paired again). [displayAddress]: the typed address, else the last good one, else the first. [lastUsedAt]:
 * when the PC last became active (epoch millis), null when no build wrote one.
 */
data class StoredPcInfo(
    val pcId: String,
    val fingerprint: String?,
    val addresses: List<ServerEndpoint>,
    val displayAddress: String?,
    val lastUsedAt: Long? = null,
    /** The device id the PC knows this phone by (clear text in the entry): the Unpair confirm's `devices revoke` line for a PC that is not active (MP6). */
    val deviceId: String? = null,
)

/** At most this many PCs are stored (red-team m12, design.md "Up to 8 PCs"); Add a PC with this many stored does not start pairing. */
const val MAX_PCS = 8

/** What [CredentialStore.save] (and [PcRecords.replace]) did with a pairing the PC accepted (MPD1). */
sealed interface SaveResult {
    /** Stored, and the active PC now. */
    data object Saved : SaveResult

    /** The form was cancelled (Back) before the commit: nothing written. */
    data object Cancelled : SaveResult

    /** Not stored, nothing written: the pair form shows why and is not busy. */
    data class Refused(val reason: SaveRefusal) : SaveResult
}

enum class SaveRefusal {
    /** A stored PC has this pc id with another certificate pin (red-team m2). */
    Collision,

    /** [MAX_PCS] PCs are stored already (red-team m12). */
    Full,
}

/** What [CredentialStore.open] did: the state it published and the entries it removed as never readable again (D28). */
data class LoadResult(val state: CredentialState, val removed: List<StoredPcInfo> = emptyList()) {
    /** A stored pairing was removed: the pair screen or Home says why. */
    val wiped: Boolean get() = removed.isNotEmpty()
}

/** What [CredentialStore.activate] did. */
enum class ActivateResult {
    /** The PC decoded; it is now the active one and [CredentialStore.state] is `Paired` with it. */
    Activated,

    /** The Keystore is temporarily unavailable: the pointer and the current PC stay; retry later. */
    Unavailable,

    /** The entry can never be read again; it was removed (and only it). */
    Unreadable,

    /** No such PC is stored. */
    Missing,
}
