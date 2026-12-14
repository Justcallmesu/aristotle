package io.github.justcallmesu.aristotle.ui.chat

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import io.github.justcallmesu.aristotle.data.chat.ApprovalChoice
import io.github.justcallmesu.aristotle.data.chat.ClarifyAnswer
import io.github.justcallmesu.aristotle.data.chat.Prompt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** RD5d (P19): the approval's buttons take a tap only once the block has held its window position for 600 ms. */
class ApprovalStillTest {
    private val t = 10_000L
    private val here = IntRect(0, 1200, 1080, 1800)

    private fun accepts(movedAt: Long?, now: Long) = ApprovalStill.accepts(movedAt, now)

    @Test
    fun aBlockNeverPositionedRefusesEveryTap() {
        assertFalse(accepts(null, 0))
        assertFalse(accepts(null, t + PromptSheetLogic.ARM_MS))
        assertFalse(accepts(null, Long.MAX_VALUE))
    }

    @Test
    fun aTapCountsFrom600msAfterTheLastMove() {
        assertFalse(accepts(t, t))
        assertFalse(accepts(t, t + 599))
        assertTrue(accepts(t, t + 600))
        assertTrue(accepts(t, t + 60_000))
        assertEquals("the same window as the prompt's own arm", 600L, PromptSheetLogic.ARM_MS)
    }

    @Test
    fun theFirstPlacementStartsTheTime() {
        val first = ApprovalStill.place(null, here, t)
        assertEquals(ApprovalStill.Placed(here, t), first)
        assertFalse(accepts(first.at, t + 599))
        assertTrue(accepts(first.at, t + 600))
    }

    @Test
    fun aSecondMoveResetsTheTime() {
        val first = ApprovalStill.place(null, here, t)
        val moved = ApprovalStill.place(first, here.translate(IntOffset(0, 120)), t + 400)
        assertEquals(t + 400, moved.at)
        assertFalse("600 ms after the first placement, 200 after the move", accepts(moved.at, t + 600))
        assertFalse(accepts(moved.at, t + 999))
        assertTrue(accepts(moved.at, t + 1000))
    }

    @Test
    fun oneWholePixelOrASizeChangeIsAMove() {
        val first = ApprovalStill.place(null, here, t)
        assertEquals(t + 1, ApprovalStill.place(first, here.translate(IntOffset(0, 1)), t + 1).at)
        assertEquals(t + 1, ApprovalStill.place(first, here.translate(IntOffset(1, 0)), t + 1).at)
        assertEquals("taller, same top", t + 1, ApprovalStill.place(first, IntRect(0, 1200, 1080, 1801), t + 1).at)
    }

    @Test
    fun layoutPassesAtTheSameBoundsKeepTheTimeSoAStillBlockArms() {
        val first = ApprovalStill.place(null, here, t)
        var placed = first
        for (frame in 1..600) placed = ApprovalStill.place(placed, IntRect(0, 1200, 1080, 1800), t + frame * 16L)
        // The same instance: the state write is a no-op, so nothing recomposes while the block stays put.
        assertSame(first, placed)
        assertTrue(accepts(placed.at, t + 600))
    }

    @Test
    fun anAnimationKeepsTheButtonsOffUntil600msAfterItSettles() {
        var placed = ApprovalStill.place(null, here, t)
        val settled = t + 1_000
        var now = settled
        // A keyboard or fold animation: the block slides 20 px per 16 ms frame for 15 frames.
        for (frame in 1..15) {
            now = settled + frame * 16L
            placed = ApprovalStill.place(placed, here.translate(IntOffset(0, -20 * frame)), now)
            assertFalse("mid-animation, frame $frame", accepts(placed.at, now))
            assertFalse(accepts(placed.at, now + 15))
        }
        assertEquals(now, placed.at)
        assertFalse(accepts(placed.at, now + 599))
        assertTrue(accepts(placed.at, now + 600))
    }

    // The dock's buttons and taps.

    private val all = Prompt.Approval("a7", 1, "make", "", listOf(ApprovalChoice.Always, ApprovalChoice.Session, ApprovalChoice.Once, ApprovalChoice.Deny))

    private fun armed(confirming: Boolean = false) = PromptSheetState(open = true, shown = Shown(all.key, confirming, at = 0, armed = true))

    @Test
    fun theDockButtonsLookOffUntilTheBlockIsStill() {
        assertTrue("armed but moving", ChatDock.buttons(all, armed(), answerable = true, still = false).off)
        assertFalse(ChatDock.buttons(all, armed(), answerable = true, still = true).off)
        val confirming = armed(confirming = true).copy(confirmAlways = all.key)
        assertTrue("the Always confirm step too", ChatDock.buttons(all, confirming, answerable = true, still = false).off)
        assertFalse(ChatDock.buttons(all, confirming, answerable = true, still = true).off)
        assertTrue("still does not override the arm", ChatDock.buttons(all, PromptSheetState(open = true, shown = Shown(all.key, false, at = 0)), answerable = true, still = true).off)
    }

    private class Recorder : PromptActions {
        val calls = mutableListOf<String>()
        override fun hide() { calls += "hide" }
        override fun closeWithdrawn() { calls += "closeWithdrawn" }
        override fun choose(key: String, choice: ApprovalChoice) { calls += "choose $key $choice" }
        override fun confirmAlways(key: String) { calls += "confirmAlways $key" }
        override fun cancelAlways() { calls += "cancelAlways" }
        override fun answerClarify(key: String, answers: Map<String, ClarifyAnswer>) { calls += "answerClarify $key" }
        override fun answerSecret(key: String, field: SecretField) { calls += "answerSecret $key" }
        override fun declineSecret(key: String, field: SecretField) { calls += "declineSecret $key" }
    }

    private fun tapEveryButton(actions: PromptActions) {
        for (choice in listOf(ApprovalChoice.Deny, ApprovalChoice.Once, ApprovalChoice.Session, ApprovalChoice.Always)) actions.choose(all.key, choice)
        actions.confirmAlways(all.key)
        actions.cancelAlways()
    }

    @Test
    fun aRefusedTapDoesNothing() {
        val real = Recorder()
        tapEveryButton(ApprovalStill.Guard(real) { false })
        assertEquals(emptyList<String>(), real.calls)
        tapEveryButton(ApprovalStill.Guard(real) { true })
        assertEquals(
            listOf("choose a7 Deny", "choose a7 Once", "choose a7 Session", "choose a7 Always", "confirmAlways a7", "cancelAlways"),
            real.calls,
        )
    }

    @Test
    fun theGuardAsksTheClockAtTapTime() {
        val real = Recorder()
        var movedAt: Long? = null
        var now = t
        val guard = ApprovalStill.Guard(real) { ApprovalStill.accepts(movedAt, now) }
        guard.choose(all.key, ApprovalChoice.Once)
        assertEquals("never placed", emptyList<String>(), real.calls)
        movedAt = t
        now = t + 599
        guard.choose(all.key, ApprovalChoice.Once)
        assertEquals(emptyList<String>(), real.calls)
        now = t + 600
        guard.choose(all.key, ApprovalChoice.Once)
        assertEquals(listOf("choose a7 Once"), real.calls)
        // The block moves (a queued row removed under it): a tap right after is dropped, before the buttons redraw.
        movedAt = t + 700
        now = t + 716
        guard.choose(all.key, ApprovalChoice.Deny)
        guard.confirmAlways(all.key)
        assertEquals(listOf("choose a7 Once"), real.calls)
    }
}
