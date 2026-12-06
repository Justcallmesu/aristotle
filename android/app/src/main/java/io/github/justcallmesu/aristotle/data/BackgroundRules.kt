package io.github.justcallmesu.aristotle.data

/** When the background link service (T10) runs. Pure. */
object BackgroundPolicy {
    /**
     * True while the service should keep the link alive: the user wants it, has not pressed Stop, and the
     * paired PC can still be reached by retrying. A process restarted by the system is still reading the
     * pairing ([CredentialState.Loading]); that keeps the service until the answer is known.
     *
     * MP4 (red-team m5, MPD5): the link is read as the active PC's ([forPc]), so a `Revoked` or `HermesUpdated` of a PC
     * that is no longer active stops nothing. A revoke of the active PC with [anotherPcStored] keeps the service too: the
     * removal switches to that PC, which the service then keeps watching.
     */
    fun keepRunning(credentials: CredentialState, link: LinkState, keepConnected: Boolean, stoppedByUser: Boolean, anotherPcStored: Boolean = false): Boolean =
        when {
            !keepConnected || stoppedByUser -> false
            credentials is CredentialState.Loading -> true
            credentials !is CredentialState.Paired -> false
            else -> when (val own = link.forPc(credentials.credentials.pcId)) {
                // Revoked wipes the pairing (or moves to another stored PC), Hermes updated waits for the user, Stopped is the user's.
                is LinkState.Revoked -> anotherPcStored
                is LinkState.HermesUpdated -> false
                LinkState.Stopped -> false
                else -> true
            }
        }

    /** Whether a PC other than the active one is stored ([pcs]): a revoke of the active one then moves to it. */
    fun anotherPcStored(credentials: CredentialState, pcs: List<StoredPcInfo>): Boolean {
        val active = (credentials as? CredentialState.Paired)?.credentials?.pcId
        return pcs.any { it.pcId != active }
    }
}

/**
 * What the service's persistent notification says (T10, Q164): [pc] is the PC's name (spec P11), or its address when
 * the PC sent none.
 */
sealed interface ConnectionNotice {
    data class Connected(val pc: String, val network: Network) : ConnectionNotice
    data class Reconnecting(val pc: String) : ConnectionNotice
    data class OfflineSince(val sinceMillis: Long) : ConnectionNotice
    data class HermesDown(val pc: String) : ConnectionNotice

    companion object {
        /**
         * Null for the states that end the service ([BackgroundPolicy]). [pc]: the active PC's address label; [name]: its
         * name (null: none known, the address is shown, as before). [pcId]: the active PC; a state of another PC (its
         * session still ending after a switch) reads as reconnecting to the active one (MP2b review MINOR 4).
         */
        fun of(state: LinkState, pc: String, pcId: String? = null, name: String? = null): ConnectionNotice? {
            val own = pcId?.let { state.forPc(it) } ?: state
            val label = name ?: pc
            return when (own) {
                is LinkState.Online -> Connected(name ?: own.endpoint.hostForUrl, own.endpoint.network)
                LinkState.Idle, LinkState.Connecting -> Reconnecting(label)
                is LinkState.Offline -> OfflineSince(own.sinceMillis)
                is LinkState.HermesDown -> HermesDown(label)
                is LinkState.Revoked, LinkState.Stopped, is LinkState.HermesUpdated -> null
            }
        }

        /** The address the notification names before the link has reported one. */
        fun pcLabel(pc: PcCredentials): String = (pc.lastGood ?: pc.addresses.firstOrNull())?.hostForUrl.orEmpty()
    }
}

/** Xiaomi, Redmi and POCO phones run MIUI/HyperOS, which stops background apps unless told not to (spec Q27). */
object DeviceMaker {
    private val XIAOMI_FAMILY = setOf("xiaomi", "redmi", "poco")

    /** From `Build.MANUFACTURER` and `Build.BRAND` (a POCO reports manufacturer `Xiaomi`, brand `POCO`). */
    fun isXiaomiFamily(manufacturer: String?, brand: String?): Boolean =
        listOf(manufacturer, brand).any { it?.trim()?.lowercase() in XIAOMI_FAMILY }
}
