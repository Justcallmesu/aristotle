package io.github.justcallmesu.aristotle.ui.chat

import io.github.justcallmesu.aristotle.data.HermesJson
import io.github.justcallmesu.aristotle.data.chat.CapturedFrames
import io.github.justcallmesu.aristotle.data.chat.ChatReducer
import io.github.justcallmesu.aristotle.data.chat.ChatState
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** RD6b R2: where the step in the status stack's first line ("Running · step N") comes from, end to end. */
class StatusStepTest {
    private fun lineOf(state: ChatState): LiveLine =
        ChatDock.liveLine(ChatStatus.lead(linkDown = false, live = true, waiting = false, running = state.running))

    @Test
    fun aTurnThatAttachedFromItsStartCarriesTheStepWhileItsToolRuns() {
        // f-busy-client1.jsonl:21 is the first tool running, after `agent.step {iteration: 1}`.
        val state = CapturedFrames.replay("f-busy-client1.jsonl", through = 21)
        assertEquals(LiveLine.Running, lineOf(state))
        assertEquals(1, state.step)
    }

    @Test
    fun theNextIterationMovesTheStepOn() {
        val state = CapturedFrames.replay("f-busy-client1.jsonl", through = 31)
        assertEquals(LiveLine.Running, lineOf(state))
        assertEquals(2, state.step)
    }

    @Test
    fun aChatOpenedMidTurnHasNoStepUntilTheNextAgentStepFrame() {
        // `session.resume` has no iteration (only `running`), so the line reads plain "Running" until Hermes sends one.
        val snapshot = HermesJson.parseToJsonElement("""{"session_id":"s","running":true,"messages":[]}""") as JsonObject
        val opened = ChatReducer.fromSnapshot("s", snapshot)
        assertEquals(LiveLine.Running, lineOf(opened))
        assertNull(opened.step)
    }
}
