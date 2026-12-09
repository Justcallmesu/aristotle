package io.github.justcallmesu.aristotle.ui.sessions

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import io.github.justcallmesu.aristotle.ui.components.LinkPathRules
import io.github.justcallmesu.aristotle.ui.theme.AristotleStyles
import io.github.justcallmesu.aristotle.ui.theme.aristotleTypography
import java.awt.Font
import java.awt.font.FontRenderContext
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * design.md §5 Home: at text size 1.15 and phone font scale 1.3 nothing clips. The meters share one row only while the effective
 * scale is at most 1.15 ([LinkPathRules.stacked]); this measures the real font against the room each meter gets on a 393 dp phone.
 */
class HomeLargeTextTest {
    private val regular: Font by lazy {
        val path = "src/main/res/font/atkinson_next_regular.ttf"
        Font.createFont(Font.TRUETYPE_FONT, listOf(File(path), File("app/$path")).first { it.exists() })
    }

    private fun widthDp(text: String, style: TextStyle, density: Density): Float = with(density) {
        regular.deriveFont(style.fontSize.toDp().value).getStringBounds(text, FontRenderContext(null, true, true)).width.toFloat()
    }

    /** The block's inner width on a 393 dp phone: the 8 dp gutters and the 20 dp padding either side. */
    private val inner = 393f - 2 * 8f - 2 * 20f
    private val gap = 16f

    @Test
    fun whileTheMetersShareARowEachValueFitsItsShareAtEveryScaleThatKeepsTheRow() {
        val rows = StringBuilder()
        for (appScale in listOf(1f, 1.15f)) {
            for (fontScale in listOf(1f, 1.15f, 1.3f)) {
                val effective = LinkPathRules.effectiveScale(fontScale, appScale)
                if (LinkPathRules.stacked(effective)) continue
                val density = Density(2.75f, fontScale)
                val value = AristotleStyles(appScale).meterValue
                val unit = aristotleTypography(appScale).bodySmall
                val share = (inner - 2 * gap) / (1f + 1f + RAM_METER_WEIGHT)
                val ram = widthDp("7.0 / 11.5", value, density) + widthDp(" GB", unit, density)
                val one = widthDp("100%", value, density)
                rows.append("app $appScale × font $fontScale: RAM $ram dp of ${share * RAM_METER_WEIGHT}, 100% $one dp of $share\n")
                assertTrue("RAM value needs $ram dp, has ${share * RAM_METER_WEIGHT} (app $appScale × font $fontScale)", ram <= share * RAM_METER_WEIGHT)
                assertTrue("a percentage needs $one dp, has $share (app $appScale × font $fontScale)", one <= share)
            }
        }
        println(rows)
    }

    @Test
    fun aboveTheLimitTheMetersStackAndEachGetsTheWholeWidth() {
        for ((appScale, fontScale) in listOf(1.15f to 1.3f, 1f to 1.3f)) {
            assertTrue(LinkPathRules.stacked(LinkPathRules.effectiveScale(fontScale, appScale)))
            val density = Density(2.75f, fontScale)
            val ram = widthDp("7.0 / 11.5", AristotleStyles(appScale).meterValue, density) + widthDp(" GB", aristotleTypography(appScale).bodySmall, density)
            assertTrue("stacked RAM value needs $ram dp of $inner", ram <= inner)
        }
    }
}
