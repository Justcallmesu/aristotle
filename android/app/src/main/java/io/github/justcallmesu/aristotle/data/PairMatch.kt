package io.github.justcallmesu.aristotle.data

/** What a pairing the PC just accepted is, next to the PCs already stored (Q153, Q160, Q163). */
sealed interface PairMatch {
    /** A new PC: stored beside the others. */
    data object None : PairMatch

    /** The same pin as stored PC [pcId]: it is that PC again (Q153), re-paired in place with its data carried over. */
    data class SamePc(val pcId: String) : PairMatch

    /**
     * The PC calls itself [name] like stored PC [pcId] but its certificate differs (Q160, Q163): the user is asked to
     * replace that row or add this as a separate PC. [storedFingerprint] is the stored pin as text, for the dialog.
     */
    data class SameName(
        val pcId: String,
        val name: String,
        val storedFingerprint: String,
        /** 2+ stored PCs carry this name (P22): there is no row to replace; only "Add as a separate PC" and Cancel are offered. */
        val several: Boolean = false,
    ) : PairMatch
}

/** Decides what a fresh pairing is; a seam so the pair form is tested without stores. */
fun interface PairMatcher {
    fun match(pin: ByteArray, serverName: String?): PairMatch

    companion object {
        /** Every pairing is a new PC (a first pairing, tests). */
        val None = PairMatcher { _, _ -> PairMatch.None }
    }
}

/**
 * [PairMatcher] over the stored PCs ([pcs], most recently used first) and their names. The pin is compared as PARSED bytes
 * (the text may differ in spacing or case, red-team m1), and BEFORE the name: the same pin is the same PC whatever it is
 * called now. The name is compared with the SERVER name the PC gave when it was last read (`pc.name`, MPD4), never with the
 * mDNS instance name and never with the user's rename.
 */
class StoredPairMatcher(
    private val pcs: () -> List<StoredPcInfo>,
    private val names: PcNames,
) : PairMatcher {
    override fun match(pin: ByteArray, serverName: String?): PairMatch {
        val stored = pcs()
        stored.firstOrNull { info -> info.fingerprint?.let(Fingerprint::parse)?.contentEquals(pin) == true }
            ?.let { return PairMatch.SamePc(it.pcId) }
        val name = serverName?.let { PcNames.clean(it) } ?: return PairMatch.None
        // Like the PC list (PcLabels groups by lower-cased name): "Desk" and "desk" are namesakes.
        val same = stored.filter { names.of(it.pcId).server.equals(name, ignoreCase = true) }
        val first = same.firstOrNull() ?: return PairMatch.None
        return PairMatch.SameName(first.pcId, name, first.fingerprint.orEmpty(), several = same.size > 1)
    }
}
