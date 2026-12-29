package io.github.justcallmesu.aristotle.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import io.github.justcallmesu.aristotle.ui.pcs.PcUi
import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Q91: stock gain / loss / flat text is at least 5.4:1 on every surface it sits on, in both themes. A screen that puts
 * stock text on a new surface adds it to [surfaces] (or, for a sheet's preview, to the colour [previewSurface] reads).
 */
class StockContrastTest {
    private val minimum = 5.4

    private fun channel(c: Float): Double = if (c <= 0.03928f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun luminance(c: Color): Double = 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)

    private fun contrast(a: Color, b: Color): Double {
        val (hi, lo) = luminance(a).let { la -> luminance(b).let { lb -> maxOf(la, lb) to minOf(la, lb) } }
        return (hi + 0.05) / (lo + 0.05)
    }

    private val roles: Map<String, (Boolean, ColorScheme) -> Color> = mapOf(
        "surface" to { _, s -> s.surface },
        "surfaceContainerLowest" to { _, s -> s.surfaceContainerLowest },
        "surfaceContainerLow" to { _, s -> s.surfaceContainerLow },
        "surfaceContainer" to { _, s -> s.surfaceContainer },
        "surfaceContainerHigh" to { _, s -> s.surfaceContainerHigh },
        "surfaceContainerHighest" to { _, s -> s.surfaceContainerHighest },
        "AristotleSurfaces.block" to { dark, s -> blockSurfaces(dark, s).block },
        "AristotleSurfaces.onBlock" to { dark, s -> blockSurfaces(dark, s).onBlock },
    )

    /** The surface the holding preview in StocksSheets.kt paints, read from its source so a change of colour is tested. */
    private fun previewSurface(): String {
        val source = PcUi.source("ui/stocks/StocksSheets.kt")
        val body = source.substringAfter("private fun PreviewBlock(").substringBefore("private fun PreviewLine(")
        val color = Regex("color = (?:MaterialTheme\\.colorScheme\\.)?([A-Za-z.]+)").find(body)?.groupValues?.get(1)
        assertTrue("PreviewBlock paints no colour I can read", color != null)
        return color!!
    }

    /** Stock text today: cards and rows on surface / Low, the stock detail and sheets on Lowest, the sheet block, the preview. */
    private val surfaces: List<String>
        get() = listOf("surface", "surfaceContainerLow", "surfaceContainerLowest", "AristotleSurfaces.block", previewSurface()).distinct()

    private fun failures(darkTheme: Boolean): List<String> {
        val scheme = if (darkTheme) AristotleDarkColors else AristotleLightColors
        val palette = if (darkTheme) StockColorsDark else StockColorsLight
        val text = mapOf("gain" to palette.gain, "loss" to palette.loss, "flat" to palette.flat)
        return surfaces.flatMap { name ->
            val background = requireNotNull(roles[name]) { "no colour role named $name" }(darkTheme, scheme)
            text.mapNotNull { (label, color) ->
                val ratio = contrast(color, background)
                if (ratio >= minimum) null else "$label on $name: %.2f".format(ratio)
            }
        }
    }

    @Test
    fun `gain loss and flat text keep 5_4 to 1 on every surface in light`() {
        assertTrue("light below $minimum: ${failures(false)}", failures(false).isEmpty())
    }

    @Test
    fun `gain loss and flat text keep 5_4 to 1 on every surface in dark`() {
        assertTrue("dark below $minimum: ${failures(true)}", failures(true).isEmpty())
    }

    @Test
    fun `the ratio is the WCAG one`() {
        assertTrue(contrast(Color.Black, Color.White).let { it > 20.99 && it < 21.01 })
        assertTrue(contrast(Color.White, Color.White) == 1.0)
    }
}
