package io.github.justcallmesu.aristotle.ui.theme

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.justcallmesu.aristotle.data.TextSize
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** RD3: the v3 tokens against docs/design.md §2, §3, §4. */
class V3ThemeTokensTest {
    private val themeSource = File("src/main/java/io/github/justcallmesu/aristotle/ui/theme/Theme.kt").readText()

    @Test
    fun blockSurfacesAreColourSchemeRolesPerMode() {
        val light = blockSurfaces(false, AristotleLightColors)
        assertEquals(AristotleLightColors.surfaceContainerLowest, light.block)
        assertEquals(AristotleLightColors.surfaceContainer, light.onBlock)
        val dark = blockSurfaces(true, AristotleDarkColors)
        assertEquals(AristotleDarkColors.surfaceContainerHigh, dark.block)
        assertEquals(AristotleDarkColors.surfaceContainerHighest, dark.onBlock)
    }

    @Test
    fun theThemeProvidesTheSurfacesFromItsOwnDarkFlagAndScheme() {
        assertTrue(themeSource.contains("LocalAristotleSurfaces provides blockSurfaces(darkTheme, colorScheme)"))
        assertTrue(themeSource.contains("colorScheme = colorScheme,"))
        assertTrue(themeSource.contains("val colorScheme = if (darkTheme) AristotleDarkColors else AristotleLightColors"))
    }

    @Test
    fun shapeRadiiMatchDesignSection3() {
        val table = listOf(
            "SquareIconButtonShape" to (SquareIconButtonShape to 14f),
            "BlockShape" to (BlockShape to 28f),
            "LargeButtonShape" to (LargeButtonShape to 14f),
            "BarShape" to (BarShape to 24f),
            "BarItemShape" to (BarItemShape to 16f),
        )
        val size = Size(200f, 200f)
        val density = Density(1f)
        for ((name, pair) in table) {
            val (shape, dp) = pair
            val corners = listOf(shape.topStart, shape.topEnd, shape.bottomStart, shape.bottomEnd).map { it.toPx(size, density) }
            assertEquals("$name", List(4) { dp }, corners)
        }
    }

    @Test
    fun spacingAndSizesMatchDesignSection4() {
        assertEquals(6.dp, Spacing.blockGap)
        assertEquals(8.dp, Spacing.blockGutter)
        assertEquals(20.dp, Spacing.blockPadding)
        assertEquals(12.dp, Spacing.barInset)
        assertEquals(8.dp, Spacing.barBottom)
        assertEquals(64.dp, Sizes.barHeight)
        assertEquals(48.dp, Sizes.barItem)
        assertEquals(40.dp, Sizes.squareButton)
        assertEquals(48.dp, Sizes.largeButton)
        assertEquals((64 + 8 + 12).dp, Sizes.barClearance)
    }

    @Test
    fun v3TypeMatchesDesignSection2AtTextSize1And1_15() {
        for (scale in listOf(1f, 1.15f)) {
            val type = aristotleTypography(scale)
            val styles = AristotleStyles(scale)
            val cases = listOf(
                Triple("displaySmall", type.displaySmall, listOf(36f, 44f, FontWeight.W400.weight.toFloat())),
                Triple("pcName", styles.pcName, listOf(28f, 36f, 400f)),
                Triple("blockTitle", styles.blockTitle, listOf(22f, 28f, 400f)),
                Triple("meterValue", styles.meterValue, listOf(22f, 28f, 400f)),
            )
            for ((name, style, expected) in cases) {
                assertEquals("$name size @$scale", expected[0] * scale, style.fontSize.value, 0.001f)
                assertEquals("$name line @$scale", expected[1] * scale, style.lineHeight.value, 0.001f)
                assertEquals("$name weight @$scale", expected[2].toInt(), style.fontWeight?.weight)
            }
            assertEquals(-0.25f * scale, type.displaySmall.letterSpacing.value, 0.001f)
            assertEquals(LiterataFamily, type.displaySmall.fontFamily)
            assertEquals(LiterataFamily, styles.pcName.fontFamily)
            assertEquals(LiterataFamily, styles.blockTitle.fontFamily)
            assertEquals(AtkinsonFamily, styles.meterValue.fontFamily)
            assertEquals("tnum", styles.meterValue.fontFeatureSettings)
            assertTrue(styles.all.containsAll(listOf(styles.pcName, styles.blockTitle, styles.meterValue)))
            // P1 guard: the global slots keep their v2 weights.
            assertEquals(500, type.titleLarge.fontWeight?.weight)
            assertEquals(500, type.headlineSmall.fontWeight?.weight)
        }
    }

    @Test
    fun existingSlotsAreUnchanged() {
        val type = aristotleTypography(1f)
        assertEquals(22f, type.titleLarge.fontSize.value, 0f)
        assertEquals(28f, type.titleLarge.lineHeight.value, 0f)
        assertEquals(TextSize.Default.scale, 1f, 0f)
    }
}
