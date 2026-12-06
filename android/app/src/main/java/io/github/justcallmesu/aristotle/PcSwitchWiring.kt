package io.github.justcallmesu.aristotle

import io.github.justcallmesu.aristotle.data.ActivePcEffects
import io.github.justcallmesu.aristotle.data.ActivePcGate
import io.github.justcallmesu.aristotle.data.NotificationTaps
import io.github.justcallmesu.aristotle.data.TapRoute
import io.github.justcallmesu.aristotle.data.stocks.StockAlertStore
import io.github.justcallmesu.aristotle.data.stocks.StockOpen
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * What an active-PC change, a forget, a posted notification and a notification tap do outside the stores (Q156, Q158, MP4
 * review 2): [AppContainer] only builds this and hands it the app's own objects, so the wiring is tested without a container.
 * The effects run on the main thread (the router and the tray are not thread-safe).
 *
 * - [activeChanged] (from a PC to a PC): the tray of the PC left is cleared atomically with the gate's change, the new PC's
 *   stock backlog is caught up ([StockAlertStore.switchedTo]) and a pending chat or stock tap is dropped. The first PC of a
 *   process (`from` null) only starts the gate: nothing of another PC to clear, and no catch-up here, because
 *   [StockAlertStore] decides that from the PC its alerts were last read for.
 * - [forgetting]: the PC's work stops; the tray goes only when it was the PC the gate follows.
 * - [postFor]: a notification of any PC but the active one is dropped.
 * - [tap]: only the active PC's tap (or one that names none) opens what it points at; another PC's opens Home.
 */
class PcSwitchWiring(
    private val gate: ActivePcGate,
    private val stockAlerts: StockAlertStore,
    /** Empties the session and stock notifications of the PC left and resets the router. */
    private val clearTray: () -> Unit,
    private val openChat: MutableStateFlow<OpenChat?>,
    private val stockOpen: MutableStateFlow<StockOpen?>,
    private val openHome: MutableStateFlow<Boolean>,
    /** A PC is being forgotten: the pair screen starts from a fresh form, an update download from it stops (m8). */
    private val onForgotten: (pcId: String) -> Unit,
    private val log: (String) -> Unit = {},
) : ActivePcEffects {
    override fun activeChanged(from: String?, to: String?) {
        if (from == null) {
            gate.follow(to)
            return
        }
        log("pc switch")
        gate.change(to) { clearTray() }
        to?.let(stockAlerts::switchedTo)
        openChat.value = null
        stockOpen.value = null
    }

    override fun forgetting(pcId: String) {
        onForgotten(pcId)
        if (pcId == gate.current) {
            clearTray()
            stockOpen.value = null
        }
    }

    /** Runs [post] only while [pcId] is the active PC (checked under the tray clear's lock, red-team M2); false when dropped. */
    fun postFor(pcId: String, post: () -> Unit): Boolean = gate.postIf(pcId, post)

    /** The PC a notification posted now is stamped with. */
    fun postedFor(): String? = gate.current

    /** A notification of [tapPc] was tapped; [activePc] answers once the stored PCs are read. */
    suspend fun tap(tapPc: String?, activePc: suspend () -> String?, open: () -> Unit) {
        when (NotificationTaps.route(tapPc, activePc())) {
            TapRoute.Open -> open()
            TapRoute.Home -> openHome.value = true
        }
    }
}
