package io.github.justcallmesu.aristotle.ui.chat

import io.github.justcallmesu.aristotle.data.chat.Attachment
import io.github.justcallmesu.aristotle.data.chat.PickKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** TR4: the composer's trailing action (Q69) and the model label (v3: the top bar's model line). */
class ComposerTr4Test {
    private val empty = ComposerState()
    private val typed = ComposerState(draft = "hi")
    private val picked = ComposerState(attachments = listOf(Attachment("a", "a.png", PickKind.Photo)))

    @Test
    fun idleOrOfflineIsSend() {
        assertEquals(ComposerTrailing.Send, ComposerLogic.trailing(online = true, running = false, command = false, composer = typed))
        assertEquals(ComposerTrailing.Send, ComposerLogic.trailing(online = false, running = true, command = false, composer = typed))
    }

    @Test
    fun busyAndEmptyIsStopAlone() {
        assertEquals(ComposerTrailing.Stop, ComposerLogic.trailing(true, true, false, empty))
        assertEquals(ComposerTrailing.Stop, ComposerLogic.trailing(true, true, false, ComposerState(draft = "  ")))
    }

    @Test
    fun busyWithWordsOrAttachmentAddsQueueAndSteer() {
        assertEquals(ComposerTrailing.StopQueueSteer, ComposerLogic.trailing(true, true, false, typed))
        assertEquals(ComposerTrailing.StopQueueSteer, ComposerLogic.trailing(true, true, false, picked))
    }

    @Test
    fun busyCommandRunsWithSend() {
        assertEquals(ComposerTrailing.StopSend, ComposerLogic.trailing(true, true, true, ComposerState(draft = "/goal x")))
    }

    @Test
    fun chipLabelJoinsModelAndEffort() {
        assertEquals("claude-opus-5-5 · Medium", ComposerLogic.modelLabel("claude-opus-5-5", "Medium"))
        assertEquals("gpt-6", ComposerLogic.modelLabel("gpt-6", null))
        assertEquals("gpt-6", ComposerLogic.modelLabel(" gpt-6 ", " "))
        assertNull(ComposerLogic.modelLabel(null, "Medium"))
        assertNull(ComposerLogic.modelLabel("  ", "Low"))
    }
}
