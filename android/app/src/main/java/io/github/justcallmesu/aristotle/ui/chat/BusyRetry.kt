package io.github.justcallmesu.aristotle.ui.chat

import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.chat.ChatFeedState
import io.github.justcallmesu.aristotle.data.chat.ChatLoadProblem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** When a chat that is busy in another Hermes runtime opens by itself (Q143). Pure. */
object BusyRetryLogic {
    /** The user's pick: one retry every 15 s. */
    const val INTERVAL_MS = 15_000L

    /** The countdown the page shows moves in steps of this. */
    const val TICK_MS = 1_000L

    /** Retry only for a chat busy elsewhere, only while it is on screen ([visible]) and the link is online. */
    fun runs(visible: Boolean, feed: ChatFeedState, link: LinkState): Boolean =
        visible && feed.problem is ChatLoadProblem.BusyElsewhere && link is LinkState.Online

    /** Only the full error page reads the seconds; under the reattach banner (the chat is loaded) nobody does, so none are published. */
    fun showsCountdown(feed: ChatFeedState): Boolean = !feed.loaded

    /** Whole seconds left of [remainingMs], rounded up, so the line never says 0 s before the retry. */
    fun secondsLeft(remainingMs: Long): Int = ((remainingMs + TICK_MS - 1) / TICK_MS).toInt()
}

/**
 * Retries a chat that is busy in another Hermes runtime ([BusyRetryLogic.runs]) every [intervalMs] and publishes the
 * seconds left in [ChatUiState.busyRetryIn]. It stops on [onVisible] false (ON_STOP, leaving, the app lock), when the
 * link goes offline, when the cause changes and when the chat loads, and with the ViewModel's scope. The background
 * service never uses it. [retry] reloads the chat; [reset] (a manual Retry) starts the countdown over. Each countdown
 * starts once [settled] returns (the load attempt in flight has published its outcome), so a retry never cancels an
 * attempt that is still waiting for Hermes; meanwhile the page shows the full interval.
 */
class ChatBusyRetry(
    private val work: CoroutineScope,
    private val state: () -> ChatUiState,
    private val change: ((ChatUiState) -> ChatUiState) -> Unit,
    private val retry: () -> Unit,
    /** Returns once no load attempt is in flight. */
    private val settled: suspend () -> Unit,
    private val intervalMs: Long = BusyRetryLogic.INTERVAL_MS,
    /** Waits [ms]; tests pass a virtual one. */
    private val sleep: suspend (Long) -> Unit = { delay(it) },
) {
    private val gate = Any()
    private var visible = false
    private var loop: Job? = null

    /** The chat screen is on screen (ON_START) or not (ON_STOP, left, hidden by the app lock). */
    fun onVisible(shown: Boolean) {
        synchronized(gate) { visible = shown }
        onState(state())
    }

    /** A manual Retry: the countdown starts again from the full interval. */
    fun reset() {
        synchronized(gate) {
            loop?.cancel()
            loop = null
        }
        onState(state())
    }

    /** Called after every state change: starts or stops the countdown. */
    fun onState(ui: ChatUiState) {
        // Started outside the lock and only once it is stored: its first tick changes the state, which comes back here.
        val started = synchronized(gate) {
            val wanted = BusyRetryLogic.runs(visible, ui.feed, ui.link)
            val running = loop.running()
            when {
                wanted && !running -> work.launch(start = CoroutineStart.LAZY) { countdown() }.also { loop = it }
                !wanted && running -> {
                    loop?.cancel()
                    loop = null
                    null
                }
                else -> null
            }
        }
        started?.start()
        if (started == null && ui.busyRetryIn != null && !counting()) change { it.copy(busyRetryIn = null) }
    }

    private fun counting(): Boolean = synchronized(gate) { loop.running() }

    /** Stored and not over: a lazy loop not started yet counts too, so a second [onState] cannot start another. */
    private fun Job?.running(): Boolean = this != null && !isCompleted && !isCancelled

    private fun shown(): Boolean = BusyRetryLogic.showsCountdown(state().feed)

    /** Publishes [seconds] only while the full error page shows them; the state flow drops a repeated null. */
    private fun publish(seconds: Int) {
        change { ui -> ui.copy(busyRetryIn = if (BusyRetryLogic.showsCountdown(ui.feed)) seconds else null) }
    }

    private suspend fun countdown() {
        while (true) {
            publish(BusyRetryLogic.secondsLeft(intervalMs))
            settled()
            var left = intervalMs
            while (left > 0) {
                val shown = shown()
                publish(BusyRetryLogic.secondsLeft(left))
                // Nothing reads the seconds under the reattach banner: sleep the rest in one go instead of waking every second.
                val step = if (shown) minOf(BusyRetryLogic.TICK_MS, left) else left
                sleep(step)
                left -= step
            }
            retry()
        }
    }
}
