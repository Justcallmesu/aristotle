package io.github.justcallmesu.aristotle.ui.chat

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.chat.ApprovalChoice
import io.github.justcallmesu.aristotle.data.chat.ClarifyAnswer
import io.github.justcallmesu.aristotle.data.chat.Prompt
import io.github.justcallmesu.aristotle.data.chat.Subagent
import io.github.justcallmesu.aristotle.data.chat.SubagentStatus
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** P19 / F6 on the real approval dock: the answer buttons wait until the block has held still 600 ms, on the test clock. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class ApprovalDockUiTest {
    @get:Rule
    val rule = createComposeRule()

    private val prompt = Prompt.Approval("a1", 1, "rm -rf build", "", listOf(ApprovalChoice.Once, ApprovalChoice.Deny))

    // The ViewModel's own arm (T12b) has passed, so only P19 holds the buttons.
    private val sheet = PromptSheetState(open = true, shown = Shown("a1", confirming = false, at = 0, armed = true))
    private val chosen = mutableListOf<ApprovalChoice>()
    private val testClock: () -> Long = { rule.mainClock.currentTime }

    @Before
    fun pauseClock() {
        rule.mainClock.autoAdvance = false
    }

    @Test
    fun `a tap inside 600 ms of the block appearing is dropped, after 600 ms Allow once answers exactly once`() {
        rule.setContent { Dock(testClock) { ApprovalDock(prompt, sheet, recorder(), answerable = true, modifier = Modifier.testTag(BLOCK)) } }
        rule.mainClock.advanceTimeBy(300)
        allowOnce().assertIsNotEnabled()
        allowOnce().performClick()
        deny().performClick()
        assertEquals(emptyList<ApprovalChoice>(), chosen)

        rule.mainClock.advanceTimeBy(400)
        allowOnce().assertIsEnabled()
        allowOnce().performClick()
        rule.mainClock.advanceTimeByFrame()
        assertEquals(listOf(ApprovalChoice.Once), chosen)
    }

    @Test
    fun `a layout change below the block moves it and re-arms the 600 ms`() {
        var below by mutableStateOf(0.dp)
        rule.setContent {
            Dock(testClock) {
                ApprovalDock(prompt, sheet, recorder(), answerable = true, modifier = Modifier.testTag(BLOCK))
                Spacer(Modifier.height(below))
            }
        }
        rule.mainClock.advanceTimeBy(700)
        allowOnce().assertIsEnabled()
        val before = block()

        below = 48.dp
        rule.waitForIdle() // sends the state change; the paused clock runs no frame
        rule.mainClock.advanceTimeBy(500)
        assertNotEquals("the block moved up", before, block())
        allowOnce().assertIsNotEnabled()
        allowOnce().performClick()
        assertEquals(emptyList<ApprovalChoice>(), chosen)

        rule.mainClock.advanceTimeBy(200)
        allowOnce().assertIsEnabled()
        allowOnce().performClick()
        rule.mainClock.advanceTimeByFrame()
        assertEquals(listOf(ApprovalChoice.Once), chosen)
    }

    @Test
    fun `a tap on the frame the block moved, before the buttons redraw as off, is dropped by the clock check`() {
        var below by mutableStateOf(0.dp)
        rule.setContent {
            Dock(testClock) {
                ApprovalDock(prompt, sheet, recorder(), answerable = true, modifier = Modifier.testTag(BLOCK))
                Spacer(Modifier.height(below))
            }
        }
        rule.mainClock.advanceTimeBy(700)
        val before = block()

        below = 48.dp
        rule.waitForIdle()
        rule.mainClock.advanceTimeByFrame()
        assertNotEquals("the block moved up", before, block())
        allowOnce().assertIsEnabled() // the move is seen after layout, so the buttons redraw a frame later
        // The accessibility click runs on this frame (an injected tap's up event would let the redraw frame run first).
        allowOnce().performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(emptyList<ApprovalChoice>(), chosen)
    }

    @Test
    fun `F6 tapping a stack header moves the block, so Allow once 100 ms later is dropped until it held still again`() {
        var subagentsOpen by mutableStateOf(false)
        rule.setContent {
            Dock(testClock) {
                ApprovalDock(prompt, sheet, recorder(), answerable = true, modifier = Modifier.testTag(BLOCK))
                StatusStack(
                    line = LiveLine.None,
                    step = null,
                    link = LinkState.Idle,
                    children = listOf(Subagent("s1", "Index the repo", SubagentStatus.Running, 0)),
                    background = BackgroundState(),
                    live = false,
                    keyboard = false,
                    subagentsOpen = subagentsOpen,
                    processesOpen = false,
                    onToggleSubagents = { subagentsOpen = !subagentsOpen },
                    onToggleProcesses = {},
                    onOpenSubagent = null,
                    onStop = {},
                )
            }
        }
        rule.mainClock.advanceTimeBy(700)
        allowOnce().assertIsEnabled()
        val before = block()

        rule.onNode(isHeading() and hasClickAction()).performClick()
        rule.waitForIdle() // sends the toggle; the paused clock runs no frame
        rule.mainClock.advanceTimeBy(100)
        assertNotEquals("the opened stack lifted the block", before, block())
        allowOnce().assertIsNotEnabled()
        allowOnce().performClick()
        assertEquals(emptyList<ApprovalChoice>(), chosen)

        rule.mainClock.advanceTimeBy(1_000)
        allowOnce().assertIsEnabled()
        allowOnce().performClick()
        rule.mainClock.advanceTimeByFrame()
        assertEquals(listOf(ApprovalChoice.Once), chosen)
    }

    @Test
    fun `F4 every P19 clock read follows the injected clock, not the frames`() {
        var now = 10_000L
        rule.setContent { Dock({ now }) { ApprovalDock(prompt, sheet, recorder(), answerable = true, modifier = Modifier.testTag(BLOCK)) } }
        // Frames run for 2 s while the injected clock stands still: the block has not held still by that clock.
        rule.mainClock.advanceTimeBy(2_000)
        allowOnce().assertIsNotEnabled()

        now += 600
        rule.mainClock.advanceTimeBy(700)
        allowOnce().assertIsEnabled()
        allowOnce().performClick()
        rule.mainClock.advanceTimeByFrame()
        assertEquals(listOf(ApprovalChoice.Once), chosen)
    }

    private fun allowOnce(): SemanticsNodeInteraction = rule.onNodeWithText("Allow once")

    private fun deny(): SemanticsNodeInteraction = rule.onNodeWithText("Deny")

    private fun block(): DpRect = rule.onNodeWithTag(BLOCK).getBoundsInRoot()

    private fun recorder(): PromptActions = Recorder(chosen)

    private companion object {
        const val BLOCK = "approval"
    }
}

/** The dock's place in the chat: blocks stacked from the bottom, so a taller stack lifts the approval above it. */
@Composable
private fun Dock(clock: () -> Long, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalApprovalClock provides clock) {
        AristotleTheme(darkTheme = false) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                Column { content() }
            }
        }
    }
}

/** Records the approval answers that got through; the dock calls nothing else in these tests. */
internal class Recorder(private val chosen: MutableList<ApprovalChoice>) : PromptActions {
    override fun choose(key: String, choice: ApprovalChoice) {
        chosen += choice
    }

    override fun hide() = Unit
    override fun closeWithdrawn() = Unit
    override fun confirmAlways(key: String) = Unit
    override fun cancelAlways() = Unit
    override fun answerClarify(key: String, answers: Map<String, ClarifyAnswer>) = Unit
    override fun answerSecret(key: String, field: SecretField) = Unit
    override fun declineSecret(key: String, field: SecretField) = Unit
}
