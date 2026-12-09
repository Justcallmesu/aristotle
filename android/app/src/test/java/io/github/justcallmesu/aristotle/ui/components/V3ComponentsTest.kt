package io.github.justcallmesu.aristotle.ui.components

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import io.github.justcallmesu.aristotle.ui.theme.AristotleDarkColors
import io.github.justcallmesu.aristotle.ui.theme.AristotleLightColors
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * RD3 / RD3b: the shared v3 composables. The project has no Compose UI test runtime (no Robolectric, no ui-test), so the
 * colour choices are pure functions tested by value, and the wiring and size rules of design.md §5 and Q67 are read from
 * the sources.
 */
class V3ComponentsTest {
    private val schemes = listOf("light" to AristotleLightColors, "dark" to AristotleDarkColors)
    private val blockColour = Color(0xFFABCDEF)

    /** The file's code lines: comments dropped, so a doc that names `NavigationBar` or `Role.Tab` does not count. */
    private fun source(name: String) = File("src/main/java/io/github/justcallmesu/aristotle/ui/components/$name").readLines()
        .filterNot { it.trimStart().let { line -> line.startsWith("*") || line.startsWith("/*") || line.startsWith("//") } }
        .joinToString("\n")

    private fun lineWith(text: String, part: String): String =
        text.lines().filter { it.contains(part) }.also { assertEquals("lines holding $part", 1, it.size) }.single()

    private fun squareColors(tone: SquareTone, scheme: ColorScheme) = squareIconButtonColors(tone, scheme, blockColour)

    // ---- SquareIconButton: colours ---------------------------------------------------------------------------------

    @Test
    fun eachSquareToneDrawsItsContainerAndContent() {
        for ((name, scheme) in schemes) {
            val block = squareColors(SquareTone.Block, scheme)
            assertEquals("$name block container", blockColour, block.container)
            assertEquals("$name block content", scheme.onSurface, block.content)
            val ghost = squareColors(SquareTone.Ghost, scheme)
            assertEquals("$name ghost container", Color.Transparent, ghost.container)
            assertEquals("$name ghost content", scheme.onSurfaceVariant, ghost.content)
            val send = squareColors(SquareTone.Primary, scheme)
            assertEquals("$name send container", scheme.primary, send.container)
            assertEquals("$name send content", scheme.onPrimary, send.content)
            val stop = squareColors(SquareTone.Error, scheme)
            assertEquals("$name stop container", scheme.errorContainer, stop.container)
            assertEquals("$name stop content", scheme.onErrorContainer, stop.content)
        }
    }

    @Test
    fun aDisabledGhostStaysTransparentAndTheFilledTonesDimLikeMaterial() {
        for ((name, scheme) in schemes) {
            assertEquals("$name ghost disabled container", Color.Transparent, squareColors(SquareTone.Ghost, scheme).disabledContainer)
            for (tone in listOf(SquareTone.Block, SquareTone.Primary, SquareTone.Error)) {
                assertEquals("$name $tone disabled container", scheme.onSurface.copy(alpha = 0.12f), squareColors(tone, scheme).disabledContainer)
            }
            for (tone in SquareTone.entries) {
                assertEquals("$name $tone disabled content", scheme.onSurface.copy(alpha = 0.38f), squareColors(tone, scheme).disabledContent)
            }
        }
    }

    // ---- SquareIconButton: wiring ----------------------------------------------------------------------------------

    @Test
    fun squareIconButtonPassesItsToneEnabledAndOnClickOn() {
        val button = source("SquareIconButton.kt")
        assertTrue("filled picks the default tone", button.contains("tone: SquareTone = if (filled) SquareTone.Block else SquareTone.Ghost"))
        assertTrue("colours come from the tone", button.contains("squareIconButtonColors(tone, MaterialTheme.colorScheme, AristotleSurfaces.block)"))
        assertTrue(button.contains("onClick = onClick,"))
        assertTrue("a disabled button is not clickable", button.contains("enabled = enabled,"))
        assertTrue(button.contains("disabledContainerColor = colors.disabledContainer"))
        assertTrue(button.contains("containerColor = colors.container"))
    }

    @Test
    fun squareIconButtonKeepsMaterialsFortyDpAndItsFortyEightDpTouchArea() {
        val button = source("SquareIconButton.kt")
        assertTrue(button.contains("FilledIconButton("))
        assertTrue(button.contains("contentDescription = label"))
        for (cap in listOf(".size(", ".height(", ".requiredSize(", "heightIn(")) assertFalse("SquareIconButton uses $cap", button.contains(cap))
    }

    // ---- FloatingBar -----------------------------------------------------------------------------------------------

    @Test
    fun floatingBarModesAreTabsInOneSelectableGroupAndActionsAreButtonsOutsideIt() {
        val bar = source("FloatingBar.kt")
        assertTrue(bar.contains("selectable(selected = selected, role = Role.Tab, onClick = { onSelectMode(mode.value) })"))
        assertTrue(bar.contains("clickable(role = Role.Button, onClick = action.onClick)"))
        assertEquals(1, Regex("""\.selectableGroup\(\)""").findAll(bar).count())
        assertTrue("the group is the modes' row, not the bar's", lineWith(bar, "selectableGroup()").contains("BarGroup(modes.size, Modifier.selectableGroup())"))
        val groupStart = bar.indexOf("selectableGroup()")
        val actionsStart = bar.indexOf("BarGroup(actions.size")
        val tabAt = bar.indexOf("Role.Tab")
        val buttonAt = bar.indexOf("Role.Button")
        assertTrue("the tab sits inside the group, the button after it", groupStart in 0 until tabAt && tabAt < actionsStart && actionsStart < buttonAt)
        assertTrue(bar.contains("val selected = mode.value == selectedMode"))
    }

    @Test
    fun everyBarItemIsNamedAndTheModesPassTheirSelection() {
        val bar = source("FloatingBar.kt")
        assertEquals("one Icon, named by the item's label", 1, Regex("""Icon\(painter = icon, contentDescription = label\)""").findAll(bar).count())
        assertFalse("no unnamed icon", bar.contains("contentDescription = null"))
        val modes = bar.substringAfter("BarGroup(modes.size").substringBefore("BarGroup(actions.size")
        assertTrue("a mode draws selected when it is the selected one", modes.contains("selected = selected,"))
        assertFalse(modes.contains("selected = false"))
        val actions = bar.substringAfter("BarGroup(actions.size")
        assertTrue("an action is never selected", actions.contains("selected = false,"))
    }

    @Test
    fun aBarItemIsAFortyEightDpClippedSquareDrawnFromItsColours() {
        val bar = source("FloatingBar.kt")
        assertTrue(bar.contains("Modifier.size(Sizes.barItem).clip(BarItemShape).background(colors.container).then(modifier)"))
        assertTrue(bar.contains("val colors = barItemColors(selected, MaterialTheme.colorScheme)"))
        assertTrue("the ripple takes the item's content colour", bar.contains("LocalContentColor provides colors.content"))
    }

    @Test
    fun floatingBarHasNoShadowNoTonalElevationAndTheFilledIconWhenSelected() {
        val bar = source("FloatingBar.kt")
        assertTrue(bar.contains("tonalElevation = 0.dp"))
        assertTrue(bar.contains("shadowElevation = 0.dp"))
        assertTrue(bar.contains("icon = if (selected) mode.selectedIcon else mode.icon"))
        assertFalse(bar.contains("NavigationBar"))
    }

    @Test
    fun theActiveBarItemIsAPrimarySquareAndTheOthersHaveNoContainer() {
        for ((name, scheme) in schemes) {
            val active = barItemColors(true, scheme)
            assertEquals("$name active container", scheme.primary, active.container)
            assertEquals("$name active content", scheme.onPrimary, active.content)
            val idle = barItemColors(false, scheme)
            assertEquals("$name idle container", Color.Transparent, idle.container)
            assertEquals("$name idle content", scheme.onSurfaceVariant, idle.content)
        }
    }

    // ---- LargePrimaryButton, Block ---------------------------------------------------------------------------------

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
    fun largePrimaryButtonClicksThroughAndTheIconIsOptional() {
        val button = source("LargePrimaryButton.kt")
        assertTrue("the click reaches the caller", button.contains("onClick = onClick,"))
        assertTrue(button.contains("icon: Painter? = null"))
        val icon = button.substringAfter("if (icon != null) {").substringBefore("}")
        assertTrue("icon and gap are drawn together", icon.contains("Icon(painter = icon") && icon.contains("Spacer(Modifier.width(Spacing.s))"))
        assertFalse("no literal gap", button.contains(".dp"))
    }

    @Test
    fun blockIsASurfaceInBlockShapeOnTheBlockColour() {
        val block = source("Block.kt")
        assertTrue(block.contains("shape = BlockShape"))
        assertTrue(block.contains("color = AristotleSurfaces.block"))
    }
}
