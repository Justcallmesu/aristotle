package io.github.justcallmesu.aristotle.ui.chat

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import io.github.justcallmesu.aristotle.data.chat.ApprovalChoice
import io.github.justcallmesu.aristotle.data.chat.Prompt
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * F5 / P20 at font scale 2.0: the countdown losing a digit (10:00 to 9:59) can pull "Needs your approval" and the
 * countdown onto one line. When the block is height-capped (its content taller than the dock's room) that shifts the
 * buttons inside it while the block's bounds stay put. P20 measures the answer rows, so the shift re-arms the 600 ms.
 *
 * The countdown reads the wall clock (not P19's injectable clock), so the test sets deadlines that read "10:xx" and
 * "9:xx" whatever the wall clock is; with tabular digits those lay out exactly like 10:00 and 9:59.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w1000dp-h1000dp", fontScale = 2f)
class ApprovalDockFontScaleTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private val chosen = mutableListOf<ApprovalChoice>()
    private var width by mutableStateOf(280.dp)
    private var tenMinutesOrMore by mutableStateOf(true)
    private var cap by mutableStateOf(2_000.dp)

    @Before
    fun pauseClock() {
        rule.mainClock.autoAdvance = false
    }

    @Test
    fun `F5 at font scale 2 the 10-00 to 9-59 tick shifts the buttons inside a capped block that does not move, which re-arms the 600 ms`() {
        assertEquals("the system font scale reaches Compose", 2f, rule.density.fontScale, 0f)
        show()
        val shiftAt = widthWhereTickShifts()
        assertNotNull("some width where the tick changes the header's wrap", shiftAt)
        width = shiftAt!!

        // Cap the block under its shorter content, as a short dock room does: it overflows (and scrolls) either way.
        tenMinutesOrMore = false
        frames()
        cap = blockBounds().let { it.bottom - it.top } - 1.dp
        tenMinutesOrMore = true
        frames()
        rule.mainClock.advanceTimeBy(700)
        allowOnce().assertIsEnabled()
        val block = blockBounds()
        val allowAt = allowInBlock()
        val oldAllow = allowOnce().fetchSemanticsNode().boundsInRoot
        assertTrue("Allow once shows inside the capped block", allowBounds().bottom <= block.bottom)

        tenMinutesOrMore = false
        rule.waitForIdle()
        rule.mainClock.advanceTimeByFrame()
        rule.onNodeWithText("Waits 9:", substring = true).assertExists()
        assertEquals("the capped block keeps its bounds", block, blockBounds())
        assertNotEquals("Allow once moved inside the block", allowAt, allowInBlock())
        // The shift is seen after layout, so the buttons redraw as off a frame later; the tap-time check drops this one.
        allowOnce().performSemanticsAction(SemanticsActions.OnClick)
        assertEquals("a tap on the frame of the shift is dropped", emptyList<ApprovalChoice>(), chosen)

        rule.mainClock.advanceTimeByFrame()
        allowOnce().assertIsNotEnabled()
        // A finger still where Allow once was, on the later choice that now covers that place (the escalation hazard).
        val (label, oldPlace) = laterChoiceOver(oldAllow)
        val hit = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().filter { it.boundsInRoot.contains(oldPlace) }
        assertEquals("the tap lands on $label, a clickable answer", listOf(label), hit.map { it.config.getOrNull(SemanticsProperties.Text)?.joinToString { t -> t.text } })
        rule.onRoot().performTouchInput { click(oldPlace) }
        rule.mainClock.advanceTimeBy(400)
        assertEquals("a tap at Allow once's old place is dropped", emptyList<ApprovalChoice>(), chosen)
        allowOnce().assertIsNotEnabled()

        rule.mainClock.advanceTimeBy(300)
        allowOnce().assertIsEnabled()
        allowOnce().performClick()
        rule.mainClock.advanceTimeByFrame()
        assertEquals("held still 600 ms, Allow once answers", listOf(ApprovalChoice.Once), chosen)
    }

    private fun show() {
        rule.setContent {
            val base = remember { System.currentTimeMillis() }
            val deadline = base + if (tenMinutesOrMore) TEN_FIFTY else NINE_FIFTY
            val prompt = Prompt.Approval("a1", 1, "rm -rf build", "Clean the build before the release", CHOICES, deadline)
            val sheet = PromptSheetState(open = true, shown = Shown("a1", confirming = false, at = 0, armed = true))
            CompositionLocalProvider(LocalApprovalClock provides { rule.mainClock.currentTime }) {
                AristotleTheme(darkTheme = false) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
                        Box(Modifier.width(width)) {
                            ApprovalDock(prompt, sheet, Recorder(chosen), answerable = true, modifier = Modifier.heightIn(max = cap).testTag(BLOCK))
                        }
                    }
                }
            }
        }
        frames()
    }

    /**
     * The first width where the tick moves Allow once within the block (uncapped, the block itself grows or shrinks).
     * Each deadline change restarts the countdown's 1 s loop, and a step runs 4 frames, so the countdown never ticks.
     */
    private fun widthWhereTickShifts(): Dp? {
        for (step in 280..1_000 step 2) {
            width = step.dp
            tenMinutesOrMore = true
            frames()
            rule.onNodeWithText("Waits 10:", substring = true).assertExists()
            val before = allowInBlock()
            tenMinutesOrMore = false
            frames()
            if (allowInBlock() != before) return step.dp
        }
        return null
    }

    private fun allowInBlock(): Dp = allowBounds().top - blockBounds().top

    // State written by the test reaches composition only once snapshot changes are sent (waitForIdle; with the clock
    // paused it runs no frame), then the frames lay it out.
    private fun frames() {
        rule.waitForIdle()
        repeat(2) { rule.mainClock.advanceTimeByFrame() }
    }

    private fun allowOnce() = rule.onNodeWithText("Allow once")

    /** The later choice whose shown part overlaps [old] after the shift, and the centre of that overlap. */
    private fun laterChoiceOver(old: Rect): Pair<String, Offset> {
        val overlaps = LATER.map { label -> label to rule.onNode(hasClickAction() and hasText(label)).fetchSemanticsNode().boundsInRoot.intersect(old) }
        val (label, overlap) = overlaps.firstOrNull { (_, it) -> it.width > 0f && it.height > 0f }
            ?: error("no later choice covers Allow once's old place: $overlaps")
        return label to overlap.center
    }

    // Unclipped: positions inside the block, whether or not it shows them.
    private fun allowBounds(): DpRect = with(rule.density) {
        val node = allowOnce().fetchSemanticsNode()
        val top = node.positionInRoot.y.toDp()
        DpRect(node.positionInRoot.x.toDp(), top, (node.positionInRoot.x + node.size.width).toDp(), top + node.size.height.toDp())
    }

    private fun blockBounds(): DpRect = rule.onNodeWithTag(BLOCK).getBoundsInRoot()

    private companion object {
        const val BLOCK = "approval"

        // "Waits 10:50 more" and "Waits 9:50 more": Countdown reads the wall clock once, at first composition, and again
        // only on a 1 s tick of the test clock, which each deadline change restarts and the test never reaches.
        const val TEN_FIFTY = 650_000L
        const val NINE_FIFTY = 590_000L
        val CHOICES = listOf(ApprovalChoice.Once, ApprovalChoice.Deny, ApprovalChoice.Session, ApprovalChoice.Always)
        val LATER = listOf("For this session", "Always allow")
    }
}
