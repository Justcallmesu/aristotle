package io.github.justcallmesu.aristotle.ui.components

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * RD3: the shared v3 composables. The project has no Compose UI test runtime (no Robolectric, no ui-test), so these
 * read the sources for the semantics and size rules of design.md §5 and the touch-target rule of Q67.
 */
class V3ComponentsTest {
    /** The file's code lines: comments dropped, so a doc that names `NavigationBar` or `Role.Tab` does not count. */
    private fun source(name: String) = File("src/main/java/io/github/justcallmesu/aristotle/ui/components/$name").readLines()
        .filterNot { it.trimStart().let { line -> line.startsWith("*") || line.startsWith("/*") || line.startsWith("//") } }
        .joinToString("\n")

    @Test
    fun floatingBarModesAreTabsInOneSelectableGroupAndActionsAreButtonsOutsideIt() {
        val bar = source("FloatingBar.kt")
        assertTrue(bar.contains("selectable(selected = selected, role = Role.Tab, onClick = { onSelectMode(mode.value) })"))
        assertTrue(bar.contains("clickable(role = Role.Button, onClick = action.onClick)"))
        assertTrue(Regex("""\.selectableGroup\(\)""").findAll(bar).count() == 1)
        val groupStart = bar.indexOf("selectableGroup()")
        val actionsStart = bar.indexOf("if (actions.isNotEmpty())")
        val tabAt = bar.indexOf("Role.Tab")
        val buttonAt = bar.indexOf("Role.Button")
        assertTrue("the tab sits inside the group, the button after it", groupStart in 0 until tabAt && tabAt < actionsStart && actionsStart < buttonAt)
        assertTrue(bar.contains("val selected = mode.value == selectedMode"))
    }

    @Test
    fun floatingBarHasNoShadowNoTonalElevationAndAPrimaryActiveItem() {
        val bar = source("FloatingBar.kt")
        assertTrue(bar.contains("tonalElevation = 0.dp"))
        assertTrue(bar.contains("shadowElevation = 0.dp"))
        assertTrue(bar.contains("color = if (selected) scheme.primary else Color.Transparent"))
        assertTrue(bar.contains("icon = if (selected) mode.selectedIcon else mode.icon"))
        assertTrue(bar.contains("Sizes.barItem"))
        assertFalse(bar.contains("NavigationBar"))
    }

    @Test
    fun squareIconButtonKeepsMaterialsFortyDpAndItsFortyEightDpTouchArea() {
        val button = source("SquareIconButton.kt")
        assertTrue(button.contains("FilledIconButton("))
        assertTrue(button.contains("contentDescription = label"))
        for (cap in listOf(".size(", ".height(", ".requiredSize(", "heightIn(")) assertFalse("SquareIconButton uses $cap", button.contains(cap))
    }

    @Test
    fun largePrimaryButtonIsFortyEightDpFullWidthAndDisablesThroughEnabled() {
        val button = source("LargePrimaryButton.kt")
        assertTrue(button.contains("fillMaxWidth().defaultMinSize(minHeight = Sizes.largeButton)"))
        assertTrue(button.contains("enabled = enabled"))
        assertTrue(button.contains("shape = LargeButtonShape"))
        assertFalse(button.contains("colors ="))
        assertFalse(button.contains("heightIn("))
    }

    @Test
    fun blockIsASurfaceInBlockShapeOnTheBlockColour() {
        val block = source("Block.kt")
        assertTrue(block.contains("shape = BlockShape"))
        assertTrue(block.contains("color = AristotleSurfaces.block"))
    }
}
