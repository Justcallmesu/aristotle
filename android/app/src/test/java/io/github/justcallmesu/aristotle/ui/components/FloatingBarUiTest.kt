package io.github.justcallmesu.aristotle.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onParent
import androidx.compose.ui.test.performClick
import io.github.justcallmesu.aristotle.testutil.registeredFirst
import io.github.justcallmesu.aristotle.ui.theme.AristotleTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** P9's floating bar as TalkBack and a finger meet it: labels, roles, the selected mode, and which callback a tap reaches. */
@RunWith(RobolectricTestRunner::class)
class FloatingBarUiTest {
    val rule = createComposeRule()

    @get:Rule
    val ordered = registeredFirst(rule)

    private enum class Mode { Chats, Stocks }

    private val picked = mutableListOf<Mode>()
    private val pressed = mutableListOf<String>()
    private var selected by mutableStateOf(Mode.Chats)

    private fun show() {
        val icon = ColorPainter(Color.Gray)
        rule.setContent {
            AristotleTheme(darkTheme = false) {
                FloatingBar(
                    modes = listOf(BarMode(Mode.Chats, "Chats", icon, icon), BarMode(Mode.Stocks, "Stocks", icon, icon)),
                    selectedMode = selected,
                    onSelectMode = { picked += it },
                    actions = listOf(BarAction("Scheduled", icon) { pressed += "Scheduled" }, BarAction("More", icon) { pressed += "More" }),
                )
            }
        }
    }

    @Test
    fun `modes are labelled tabs, actions are labelled buttons that are never selectable`() {
        show()
        for (mode in listOf("Chats", "Stocks")) {
            rule.onNodeWithContentDescription(mode).assert(hasRole(Role.Tab)).assert(isSelectable()).assert(hasClickAction())
            // The group is what lets TalkBack say "tab 1 of 2".
            rule.onNodeWithContentDescription(mode).onParent().assert(selectableGroup)
        }
        for (action in listOf("Scheduled", "More")) {
            rule.onNodeWithContentDescription(action).assert(hasRole(Role.Button)).assert(!isSelectable()).assert(hasClickAction())
            rule.onNodeWithContentDescription(action).onParent().assert(!selectableGroup)
        }
    }

    @Test
    fun `the active mode is announced as selected and follows the caller`() {
        show()
        rule.onNodeWithContentDescription("Chats").assertIsSelected()
        rule.onNodeWithContentDescription("Stocks").assertIsNotSelected()
        selected = Mode.Stocks
        rule.onNodeWithContentDescription("Stocks").assertIsSelected()
        rule.onNodeWithContentDescription("Chats").assertIsNotSelected()
    }

    @Test
    fun `each tap reaches its own callback and nothing else`() {
        show()
        rule.onNodeWithContentDescription("Stocks").performClick()
        assertEquals(listOf(Mode.Stocks), picked)
        assertEquals(emptyList<String>(), pressed)

        rule.onNodeWithContentDescription("More").performClick()
        rule.onNodeWithContentDescription("Scheduled").performClick()
        assertEquals(listOf("More", "Scheduled"), pressed)
        assertEquals(listOf(Mode.Stocks), picked)
    }

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    private val selectableGroup = SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup)
}
