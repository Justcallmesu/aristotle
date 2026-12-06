package io.github.justcallmesu.aristotle.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** What [PcSwitcher.switchTo] did ([CredentialStore.activate]). */
enum class SwitchResult {
    /** That PC is the active one now. */
    Activated,

    /** The Keystore could not open it right now: the current PC stays; try again later. */
    Unavailable,

    /** It can never be read again: it was removed (only it) and the current PC stays; [PcSwitcher.removed] names it. */
    Unreadable,

    /** No such PC is stored. */
    Missing,
}

/** What [PcSwitcher.addPc] did. */
enum class AddPcResult {
    /** The pair form opens ([PcSwitcher.addRequest]). */
    Started,

    /** [MAX_PCS] PCs are stored: nothing starts; the caller says so. */
    LimitReached,
}

/** Why a PC left the list. */
enum class RemovalReason {
    /** The PC refused this phone's token (revoked there). */
    Revoked,

    /** Its stored pairing can never be read again (D28). */
    Unreadable,

    /** The user unpaired it in Settings (Q152). */
    Unpaired,

    /** The user chose "Pair again" on the Keystore page. */
    PairAgain,
}

/** Q157: [name] left the list for [reason] while another PC stayed; Home's banner (MP6) shows it until [PcSwitcher.removedShown]. */
data class PcRemoved(val pcId: String, val name: String, val reason: RemovalReason)

/**
 * One stored PC as the switch sheet and the Settings list show it (MP6). [name]: what to call it (the user's rename,
 * else the PC's own name, else [address], else the pc id); [serverName] and [userName] as stored; [lastUsedAt] when it
 * last became active; [active]: the PC the pointer names (also while its token cannot be opened).
 */
data class PcView(
    val pcId: String,
    val name: String,
    val serverName: String?,
    val userName: String?,
    val address: String?,
    val lastUsedAt: Long?,
    val active: Boolean,
    /** The address a PC is shown by, without a port (the sheet's second line); null when it has none stored. */
    val host: String? = null,
    /** The stored pin text, for the duplicate-name suffix. */
    val fingerprint: String? = null,
    /** This phone's id on that PC (the revoke command); null when none is known. */
    val deviceId: String? = null,
) {
    companion object {
        /** The one place a stored PC becomes a [PcView]: [name] is [PcNames.label] (user rename > server name > host[:port]). */
        fun of(info: StoredPcInfo, pointer: String?, name: PcName?): PcView = PcView(
            pcId = info.pcId,
            name = PcNames.label(name, info.displayAddress, info.pcId),
            serverName = name?.server,
            userName = name?.user,
            address = info.displayAddress,
            lastUsedAt = info.lastUsedAt,
            active = info.pcId == pointer,
            host = (info.addresses.firstOrNull { it.baseUrl == info.displayAddress } ?: info.addresses.firstOrNull())?.hostForUrl,
            fingerprint = info.fingerprint,
            deviceId = info.deviceId,
        )

        /** [stored] in the store's order (most recently used first), [names] by pc id, [pointer] the active PC's id. */
        fun build(stored: List<StoredPcInfo>, names: Map<String, PcName>, pointer: String?): List<PcView> =
            stored.map { of(it, pointer, names[it.pcId]) }
    }
}

/** What changes outside the stores when the active PC changes or a PC is forgotten; the app's notifications and screens. */
interface ActivePcEffects {
    /**
     * The active PC moved from [from] to [to] (null: none is left). The old PC's notifications, router state, stock tray
     * and pending taps go; [to]'s stock backlog is marked seen before its long-poll can notify (Q156, Q158). [from] null:
     * the first PC since the process started (or since none was paired): nothing to clear, as before multi-PC.
     */
    fun activeChanged(from: String?, to: String?)

    /** [pcId] is about to be forgotten: work still running for it (an app update download, m8) stops. */
    fun forgetting(pcId: String)
}

/**
 * Switching the active PC and forgetting ONE PC (MP4), for every caller, as the UI (MP6) calls it. [forget] removes one PC
 * and everything this phone keeps for it ([PcRecords.unpair] for Unpair, [PcForget.forget] for the others); [effects]
 * clears what the screens and notifications hold of the PC left.
 *
 * A revoke arrives as an event ([start]), not a state, so a switch right after it cannot hide it (MP2b review item 2).
 * With another PC stored a removal moves to the most recently used one ([CredentialStore.remove]) and raises [removed]
 * (Q157; a second removal replaces the first, Q164); [pairScreen] is set only when no PC is left (MP2 NIT-2).
 */
class PcSwitcher(
    private val scope: CoroutineScope,
    private val credentials: CredentialStore,
    private val names: PcNames,
    private val forget: suspend (pcId: String, reason: RemovalReason) -> Unit,
    private val effects: ActivePcEffects,
) {
    /** One removal at a time: each reads the list it leaves behind for its notice. */
    private val removals = Mutex()

    /** The active PC's id as the pointer names it (MPD2): also while its token cannot be opened; null when none is stored. */
    val activePcId: StateFlow<String?> = credentials.pointer

    /** Every stored PC, most recently used first ([PcView]). Never opens the Keystore. Built on first use (after the start step). */
    val pcs: StateFlow<List<PcView>> by lazy {
        combine(credentials.pcs, credentials.pointer, names.all) { list, pointer, known -> PcView.build(list, known, pointer) }.stateIn(scope, SharingStarted.Eagerly, emptyList())
    }

    private val removedNotice = MutableStateFlow<PcRemoved?>(null)

    /** The last PC removed while another one stayed (Q157 Home banner); null once shown or when none was. */
    val removed: StateFlow<PcRemoved?> = removedNotice.asStateFlow()

    private val pairReason = MutableStateFlow<RemovalReason?>(null)

    /** Why the app is on the pair screen after the last PC went (today's notice); null when it went for no reason to tell. */
    val pairScreen: StateFlow<RemovalReason?> = pairReason.asStateFlow()

    private val repair = MutableStateFlow<String?>(null)

    /**
     * Home's error page "Pair again" (Q160, red-team M5 caller c): the PC whose re-pair form the screens open. Nothing is
     * forgotten: the PC stays stored until a new pairing replaces it (MP5 carries its settings over). Cleared by a switch.
     */
    val repairRequest: StateFlow<String?> = repair.asStateFlow()

    /** Asks for [pcId]'s re-pair form ([repairRequest]); a PC no longer stored is ignored. */
    fun pairAgain(pcId: String) {
        if (credentials.pcs.value.any { it.pcId == pcId }) repair.value = pcId
    }

    /** The re-pair [switchAndPairAgain] wants once its switch lands: [followActive] turns it into [repairRequest] atomically. */
    @Volatile
    private var repairAfterSwitch: String? = null

    /**
     * Settings' "Pair again" on a PC that is not the active one (MP6): switches to [pcId] and records its re-pair request in
     * the same step, so the switch's own request clearing ([followActive]) cannot drop it. Not switched (Unavailable,
     * Unreadable, Missing): no request. The active PC itself: just the request.
     */
    suspend fun switchAndPairAgain(pcId: String): SwitchResult {
        if (credentials.pointer.value == pcId) {
            pairAgain(pcId)
            return SwitchResult.Activated
        }
        repairAfterSwitch = pcId
        try {
            val result = switchTo(pcId)
            if (result != SwitchResult.Activated) repairAfterSwitch = null
            return result
        } finally {
            // A throw (storage) must not leave the marker for a later plain switch to turn into a re-pair form.
            if (repairAfterSwitch == pcId && credentials.pointer.value != pcId) repairAfterSwitch = null
        }
    }

    /** The re-pair form for [pcId] was opened. */
    fun repairShown(pcId: String) {
        repair.compareAndSet(pcId, null)
    }

    private val addAsked = MutableStateFlow(false)

    /** "Add a PC" was asked ([addPc]): the screens open the pair form over the stored PCs and call [addShown]. */
    val addRequest: StateFlow<Boolean> = addAsked.asStateFlow()

    /**
     * Entry point of "Add a PC" for the Settings list and the switch sheet (MP6): starts the pair form beside the stored PCs
     * ([addRequest]), or answers [AddPcResult.LimitReached] and starts nothing when [MAX_PCS] are stored (red-team m12); the
     * caller shows `R.string.pc_limit_reached`. Back from the form stores nothing. A plain save makes the new PC active.
     */
    fun addPc(): AddPcResult {
        if (credentials.entryCount() >= MAX_PCS) return AddPcResult.LimitReached
        addAsked.value = true
        return AddPcResult.Started
    }

    /** The pair form for "Add a PC" was opened. */
    fun addShown() {
        addAsked.value = false
    }

    /**
     * The Keystore page's "Pair again" (red-team M5 caller d): the PC the pointer names goes (with another PC stored the
     * app moves to it and [removed] names the one gone); with no pointer, the most recently used one. False: no PC is
     * stored to name (the caller wipes what is left).
     */
    suspend fun pairAgainUnavailable(): Boolean {
        val pcId = credentials.pointer.value ?: credentials.pcs.value.firstOrNull()?.pcId ?: return false
        remove(pcId, RemovalReason.PairAgain)
        return true
    }

    /** Starts following [revokes] (each PC that refused this phone) and the active PC. Call once. */
    fun start(revokes: Flow<String>): Job = scope.launch {
        launch { revokes.collect { pcId -> revoked(pcId) } }
        launch { followActive() }
    }

    /** Reads the stored PCs (at start, and Retry on the Keystore page); an entry found unreadable is forgotten (D28, Q157). */
    suspend fun load() {
        val known = names.all.value
        val result = credentials.open()
        for (gone in result.removed) {
            val label = PcNames.label(known[gone.pcId], gone.displayAddress, gone.pcId)
            removals.withLock {
                effects.forgetting(gone.pcId)
                forget(gone.pcId, RemovalReason.Unreadable)
                announce(gone.pcId, label, RemovalReason.Unreadable)
            }
        }
    }

    /** Makes [pcId] the active PC (Q149). On [SwitchResult.Unreadable] that PC is forgotten and [removed] names it. */
    suspend fun switchTo(pcId: String): SwitchResult {
        val label = labelOf(pcId)
        return when (credentials.activate(pcId)) {
            ActivateResult.Activated -> SwitchResult.Activated
            ActivateResult.Unavailable -> SwitchResult.Unavailable
            ActivateResult.Missing -> SwitchResult.Missing
            ActivateResult.Unreadable -> {
                removals.withLock {
                    effects.forgetting(pcId)
                    forget(pcId, RemovalReason.Unreadable)
                    announce(pcId, label, RemovalReason.Unreadable)
                }
                SwitchResult.Unreadable
            }
        }
    }

    /**
     * Forgets [pcId] for [reason] (Settings' Unpair, the Keystore page's "Pair again"; a revoke comes through [start]).
     * THAT PC goes, whichever is active by the time this runs. A PC no longer stored changes and announces nothing (a
     * double tap, a revoke that raced the user's own Unpair; MP4 review 3): the check runs inside the removal lock. A PC the
     * store found unreadable on the way to the next one (it goes with the removal, [CredentialStore.remove]) is forgotten
     * and announced too, after [pcId]'s notice, so the user never loses a PC silently (MP4 review 4, Q157).
     */
    suspend fun remove(pcId: String, reason: RemovalReason) = removals.withLock {
        if (!stored(pcId)) return@withLock
        val before = credentials.pcs.value
        val known = names.all.value
        val labels = before.associate { it.pcId to PcNames.label(known[it.pcId], it.displayAddress, it.pcId) }
        effects.forgetting(pcId)
        forget(pcId, reason)
        announce(pcId, labels[pcId] ?: pcId, reason)
        val left = credentials.pcs.value.mapTo(HashSet()) { it.pcId }
        for (dead in before.map { it.pcId }.filter { it != pcId && it !in left }) {
            effects.forgetting(dead)
            forget(dead, RemovalReason.Unreadable)
            announce(dead, labels.getValue(dead), RemovalReason.Unreadable)
        }
    }

    /** Listed, or the PC the pointer names (its entry can be listed only by its clear text, which may not parse). */
    private fun stored(pcId: String): Boolean = credentials.pcs.value.any { it.pcId == pcId } || credentials.pointer.value == pcId

    /**
     * The PC Aristotle goes to when [pcId] is removed (Q164, the Unpair confirm names it): the active PC when [pcId] is not
     * the active one (it stays), else what [remove] would pick: the most recently used other PC that the Keystore can open
     * (an unreadable entry is skipped as the removal skips it, [CredentialStore.nextAfter]). Null: none, the pair screen follows.
     * Opens the Keystore, so it suspends.
     */
    suspend fun nextAfterRemoving(pcId: String): String? = credentials.nextAfter(pcId)

    /** The banner was shown (or dismissed). */
    fun removedShown() {
        removedNotice.value = null
    }

    /** The pair screen showed its notice. */
    fun pairScreenShown() {
        pairReason.value = null
    }

    /** A revoke of a PC no longer stored (forgotten meanwhile) changes nothing. */
    private suspend fun revoked(pcId: String) {
        if (credentials.pcs.value.none { it.pcId == pcId }) return
        remove(pcId, RemovalReason.Revoked)
    }

    /** With another PC left: the Home banner and no pair-screen notice; with none: today's pair-screen notice. */
    private fun announce(pcId: String, label: String, reason: RemovalReason) {
        if (credentials.pcs.value.isNotEmpty()) {
            pairReason.value = null
            removedNotice.value = PcRemoved(pcId, label, reason)
        } else {
            removedNotice.value = null
            pairReason.value = reason
        }
    }

    private suspend fun followActive() {
        var last: String? = null
        credentials.state.collect { state ->
            val now = (state as? CredentialState.Paired)?.credentials?.pcId
            when {
                now != null && now != last -> {
                    // A switch that came with a re-pair request keeps it; any other change clears a pending one.
                    repair.value = repairAfterSwitch?.takeIf { it == now }
                    repairAfterSwitch = null
                    addAsked.value = false
                    effects.activeChanged(last, now)
                    last = now
                }
                state is CredentialState.Unpaired -> {
                    repair.value = null
                    addAsked.value = false
                    last?.let { effects.activeChanged(it, null) }
                    last = null
                }
            }
        }
    }

    private fun labelOf(pcId: String): String {
        val info = credentials.pcs.value.firstOrNull { it.pcId == pcId }
        return PcNames.label(names.all.value[pcId], info?.displayAddress, pcId)
    }
}

/**
 * The tray belongs to the active PC (Q150, Q158): a notification is posted only for it, and the active-PC change clears
 * the tray under the same lock, so an alert of the PC left can never land after that clear (red-team M2). Thread-safe.
 */
class ActivePcGate {
    private var active: String? = null

    /** The PC whose notifications may be posted now. */
    val current: String? @Synchronized get() = active

    /** The active PC is [pcId] now; [clear] empties the tray of the one left, atomically with the change. */
    @Synchronized
    fun change(pcId: String?, clear: () -> Unit) {
        active = pcId
        clear()
    }

    /** The active PC at start or after a load, without a tray clear (the first PC since the process started). */
    @Synchronized
    fun follow(pcId: String?) {
        active = pcId
    }

    /** Runs [post] only while [pcId] is the active PC; false when it was dropped. */
    @Synchronized
    fun postIf(pcId: String, post: () -> Unit): Boolean {
        if (pcId != active) return false
        post()
        return true
    }
}

/** Where a notification tap goes (Q158, red-team m6). */
enum class TapRoute {
    /** Its PC is the active one (or it names none, an older build's): open what it points at. */
    Open,

    /** It belongs to another PC: Home, and nothing else. */
    Home,
}

object NotificationTaps {
    /** [tapPc]: the PC the notification was posted for (null: an older build's, which had one PC). */
    fun route(tapPc: String?, activePc: String?): TapRoute = if (tapPc == null || tapPc == activePc) TapRoute.Open else TapRoute.Home
}
