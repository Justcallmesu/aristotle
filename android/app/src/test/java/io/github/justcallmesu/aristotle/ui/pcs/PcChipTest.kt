package io.github.justcallmesu.aristotle.ui.pcs

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.OfflineCause
import io.github.justcallmesu.aristotle.data.PcName
import io.github.justcallmesu.aristotle.ui.theme.aristotleTypography
import java.awt.Font
import java.awt.font.FontRenderContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** design.md §5 PC chip: names, duplicate suffix, status text by state, the chip on every Home page, and its layout at Large text. */
class PcChipTest {
    private val home = PcUi.source("ui/sessions/SessionsScreen.kt")
    private val chip = PcUi.source("ui/pcs/PcChip.kt")

    // ---- name rules -------------------------------------------------------------------------------------------------

    @Test
    fun theNameIsTheUsersRenameThenTheServersNameThenTheAddressThenThePcId() {
        val lan = PcUi.stored("pc1", "192.168.1.42")
        fun nameOf(names: Map<String, PcName>) = PcUi.entries(lan, names = names).single().name
        assertEquals("mine", nameOf(mapOf("pc1" to PcName(server = "little-boy", user = "mine"))))
        assertEquals("little-boy", nameOf(mapOf("pc1" to PcName(server = "little-boy"))))
        assertEquals("192.168.1.42", nameOf(emptyMap()))
        assertEquals("pc9", PcEntries.build(listOf(io.github.justcallmesu.aristotle.data.StoredPcInfo("pc9", null, emptyList(), null)), emptyMap(), null).single().name)
    }

    @Test
    fun theFallbackAddressIsTheHostNeverTheBaseUrl() {
        val entry = PcUi.entries(PcUi.stored("pc1", "192.168.1.42")).single()
        assertEquals("192.168.1.42", entry.host)
        assertFalse(entry.name.contains("https"))
        assertFalse(entry.name.contains(":8760"))
    }

    @Test
    fun controlAndBidiCharactersAreStrippedAndTheNameIsCutAt32WithAnEllipsis() {
        assertEquals("little-boy", PcNameRules.display("\u202Elittle\u2066-boy\u202C"))
        val exact = "a".repeat(32)
        assertEquals(exact, PcNameRules.display(exact))
        assertEquals("a".repeat(32) + "…", PcNameRules.display("a".repeat(33)))
        assertEquals("b".repeat(32) + "…", PcNameRules.display("b".repeat(80)))
        // The cut is by character, not in the middle of a surrogate pair.
        val emoji = "\uD83D\uDDA5".repeat(40)
        val cut = PcNameRules.display(emoji)
        assertEquals("\uD83D\uDDA5".repeat(32) + "…", cut)
    }

    @Test
    fun twoPcsWithTheSameNameShowTheFirstFourHexOfTheirPin() {
        val entries = PcUi.entries(
            PcUi.stored("a", "192.168.1.5", PcUi.pin("4F2A91C0")),
            PcUi.stored("b", "192.168.1.6", PcUi.pin("77D103BE")),
            PcUi.stored("c", "192.168.1.7", PcUi.pin("1111")),
            names = mapOf("a" to PcName(server = "little-boy"), "b" to PcName(server = "Little-Boy"), "c" to PcName(server = "other")),
        )
        val labels = PcLabels.of(entries)
        assertEquals(PcLabel("little-boy", "4F2A"), labels["a"])
        assertEquals("little-boy · 4F2A", labels.getValue("a").text)
        assertEquals(PcLabel("Little-Boy", "77D1"), labels["b"])
        assertNull("a PC with its own name has no suffix", labels.getValue("c").suffix)
        assertEquals("other", labels.getValue("c").text)
    }

    @Test
    fun theSuffixGrowsToEightWhenTheFirstFourCollideAndOnlyForThosePcs() {
        val entries = PcUi.entries(
            PcUi.stored("a", "10.0.0.1", PcUi.pin("4F2A91C0")),
            PcUi.stored("b", "10.0.0.2", PcUi.pin("4F2A03BE")),
            PcUi.stored("c", "10.0.0.3", PcUi.pin("9999AAAA")),
            names = mapOf("a" to PcName(server = "box"), "b" to PcName(server = "box"), "c" to PcName(server = "box")),
        )
        val labels = PcLabels.of(entries)
        assertEquals("4F2A91C0", labels.getValue("a").suffix)
        assertEquals("4F2A03BE", labels.getValue("b").suffix)
        assertEquals("9999", labels.getValue("c").suffix)
    }

    @Test
    fun aPcWithoutAStoredPinCannotCarryASuffix() {
        val entries = PcUi.entries(
            PcUi.stored("a", "10.0.0.1", null),
            PcUi.stored("b", "10.0.0.2", PcUi.pin("ABCD")),
            names = mapOf("a" to PcName(server = "box"), "b" to PcName(server = "box")),
        )
        val labels = PcLabels.of(entries)
        assertNull(labels.getValue("a").suffix)
        assertEquals("ABCD", labels.getValue("b").suffix)
    }

    // ---- status and state -------------------------------------------------------------------------------------------

    private val online = LinkState.Online("pc1", PcUi.tailscale("100.74.61.96"), 1)
    private val offline = LinkState.Offline("pc1", 5, OfflineCause.ConnectionLost, "", null, 1, null)

    @Test
    fun theStatusTextFollowsTheLinkStateAsDesignedAndTheIconSwapsOnlyOffline() {
        assertEquals(PcStatusLine.Via(Network.Tailscale), PcChipRules.status(online))
        assertEquals(PcStatusLine.Via(Network.Lan), PcChipRules.status(LinkState.Online("pc1", PcUi.lan("10.0.0.2"), 1)))
        assertEquals(PcStatusLine.OfflineSince(5), PcChipRules.status(offline))
        assertEquals(PcStatusLine.Connecting, PcChipRules.status(LinkState.Connecting))
        assertEquals(PcStatusLine.Connecting, PcChipRules.status(LinkState.Idle))
        assertEquals(PcStatusLine.Address, PcChipRules.status(LinkState.Stopped))
        assertEquals(PcState.Connected, PcChipRules.state(online))
        assertEquals(PcState.Offline, PcChipRules.state(offline))
        assertEquals(PcState.Connecting, PcChipRules.state(LinkState.Connecting))
        assertEquals(io.github.justcallmesu.aristotle.R.drawable.ic_cloud_off, PcChipRules.icon(offline))
        assertEquals(io.github.justcallmesu.aristotle.R.drawable.ic_computer, PcChipRules.icon(online))
        assertEquals(io.github.justcallmesu.aristotle.R.drawable.ic_computer, PcChipRules.icon(LinkState.Connecting))
    }

    @Test
    fun everyLinkStateHasAWordAndALine() {
        val states = listOf(
            online, offline, LinkState.Idle, LinkState.Connecting, LinkState.Stopped, LinkState.Revoked("pc1"),
            LinkState.HermesDown("pc1", "", PcUi.lan("10.0.0.2")), LinkState.HermesUpdated("pc1", "", PcUi.lan("10.0.0.2")),
        )
        for (s in states) {
            PcChipRules.state(s)
            PcChipRules.status(s)
        }
        assertEquals(PcState.Connected, PcChipRules.state(LinkState.HermesDown("pc1", "", PcUi.lan("10.0.0.2"))))
    }

    // ---- the chip is on every Home page -----------------------------------------------------------------------------

    @Test
    fun theChipIsInTheHeadWhichEveryHomePageDrawsAndNoPcLineIsLeft() {
        val content = home.substringAfter("fun SessionsContentView(")
        val head = content.indexOf("HomeHead(state, address, timeText, actions, pcs, switch = stocks)")
        val stocksBranch = content.indexOf("if (stocksShown) {")
        val search = content.indexOf("if (state.searching) {")
        assertTrue("the head is drawn before the Stocks / list branches, so Chats, Stocks, offline and error pages all have it", head in (search + 1) until stocksBranch)
        assertTrue(home.contains("HomePcChip(pcs, state.link, address, timeText)"))
        assertEquals("one chip composable serves the head", 1, Regex("HomePcChip\\(").findAll(home).count())
        assertFalse("the old PC line is gone", home.contains("PcLine("))
        assertFalse(home.contains("showPcLine"))
        // Hidden only while searching: the search head replaces HomeHead.
        assertTrue(content.substring(search, head).contains("SearchHead(state.query, actions)"))
    }

    @Test
    fun retryNowMovedFromTheHeadIntoTheOfflineNotice() {
        val notice = PcUi.source("ui/sessions/OfflineBanner.kt")
        assertTrue(notice.contains("fun OfflineNotice(offline: LinkState.Offline, address: String, listedAt: String?, onRetry: () -> Unit)"))
        assertTrue(notice.contains("TextButton(onClick = onRetry"))
        assertTrue(notice.contains("R.string.conn_retry_now"))
        assertFalse("not on the chip row", chip.contains("conn_retry_now") || home.contains("conn_retry_now"))
        assertTrue(home.contains("OfflineNotice(it, address, state.listedAt, onRetry)"))
    }

    @Test
    fun theChipFollowsTheSpecShapeAndSemantics() {
        assertTrue(chip.contains("FlowRow("))
        assertTrue(chip.contains("itemVerticalAlignment = Alignment.CenterVertically"))
        assertTrue(chip.contains("shape = MaterialTheme.shapes.small"))
        assertTrue(chip.contains("color = Color.Transparent"))
        assertTrue(chip.contains("BorderStroke(CHIP_BORDER, colors.outline)"))
        assertTrue(chip.contains("contentColor = colors.onSurface"))
        // Name: labelLarge, one line, ellipsis, shrinks before the icons do.
        assertTrue(chip.replace(Regex("\\s+"), " ").contains("style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)"))
        // One node: a button named by pc_switch_description, the visible texts and icons not read twice.
        assertTrue(chip.contains("clearAndSetSemantics"))
        assertTrue(chip.contains("role = Role.Button"))
        assertTrue(chip.contains("R.string.pc_switch_description"))
        assertTrue(chip.contains("onClick(label = clickLabel)"))
        assertEquals("both icons are decoration", 2, Regex("contentDescription = null").findAll(chip).count())
        assertFalse("no fill, no red", chip.contains("colors.error") || chip.contains("containerColor"))
        assertFalse("no pills (§3)", chip.contains("CircleShape") || chip.contains("RoundedCornerShape(50"))
    }

    @Test
    fun theChipIsAThirtyTwoDpSurfaceWhoseTouchAreaIsMaterialsMinimumFromTheTheme() {
        assertTrue(chip.contains("heightIn(min = CHIP_HEIGHT)"))
        assertEquals(32, Regex("CHIP_HEIGHT = (\\d+)\\.dp").find(chip)!!.groupValues[1].toInt())
        assertTrue("Surface(onClick) carries Material's minimum interactive size", chip.contains("Surface(\n            onClick = onOpen,"))
        // Only the theme sets the minimum (TouchTargetTest, Q67); the chip never stretches itself to 48 dp.
        assertFalse(chip.contains("LocalMinimumInteractive"))
        assertFalse(chip.contains("heightIn(min = Sizes.minTouchTarget)"))
    }

    // ---- Large text: the real fonts, the real styles, a real Density --------------------------------------------------

    private val semibold: Font by lazy { Font.createFont(Font.TRUETYPE_FONT, PcUi.main("res/font/atkinson_next_semibold.ttf")) }

    private fun widthDp(text: String, style: TextStyle, density: Density): Float = with(density) {
        val dp = style.fontSize.toDp().value
        val tracking = style.letterSpacing.toDp().value * text.length
        semibold.deriveFont(dp).getStringBounds(text, FontRenderContext(null, true, true)).width.toFloat() + tracking
    }

    /** Chip chrome next to the name: 10 + 18 + 6 | name | 6 + 18 + 6 (start padding, icon, gap; gap, caret, end padding). */
    private val chromeDp = 10f + 18f + 6f + 6f + 18f + 6f

    /** Head column: the screen minus the 16 / 8 dp head padding minus the profile button (8 gap, 12 + name + 8 + 40 mark + 4). */
    private fun columnDp(screenDp: Float, profileNameDp: Float) = screenDp - 16f - 8f - (8f + 12f + profileNameDp + 8f + 40f + 4f)

    @Test
    fun atLargeTextAndAPhoneFontScaleTheLineHeightStaysInsideTheChip() {
        for (appScale in listOf(1f, 1.15f)) {
            val style = aristotleTypography(appScale).labelLarge
            for (fontScale in listOf(1f, 1.3f)) {
                val line = with(Density(2.75f, fontScale)) { style.lineHeight.toDp().value }
                assertTrue("app $appScale × font $fontScale: line $line dp must fit the 32 dp chip (it grows with heightIn, never clips)", line <= 32f)
            }
        }
    }

    @Test
    fun at393DpAndLargeTextTheChipFitsBesideTheProfileButtonAndTheNameEllipsizesOnlyWhenTheChipAloneIsTooWide() {
        val rows = StringBuilder()
        for (appScale in listOf(1f, 1.15f)) {
            val style = aristotleTypography(appScale).labelLarge
            for (fontScale in listOf(1f, 1.3f)) {
                val density = Density(2.75f, fontScale)
                val profile = widthDp("default", style, density).coerceAtMost(120f)
                val column = columnDp(393f, profile)
                val worstColumn = columnDp(393f, 120f)
                for (name in listOf("little-boy", "cachyos-asus-1")) {
                    val chip = chromeDp + widthDp(name, style, density)
                    rows.append("app $appScale × font $fontScale ($name): chip $chip dp in $column dp\n")
                    assertTrue("$name must not need an ellipsis beside a typical profile name at app $appScale × font $fontScale: $chip > $column", chip <= column)
                }
                // The worst case (a 120 dp profile name, a 32-character PC name): the name gets what is left, the caret stays.
                val room = worstColumn - chromeDp
                rows.append("worst: name room $room dp in $worstColumn dp\n")
                assertTrue("app $appScale × font $fontScale: only $room dp of name beside the longest profile name", room >= 64f)
            }
        }
        println(rows)
    }

    @Test
    fun theHeadStaysSmallEnoughOnA490DpTallLandscapePhoneAtLargeText() {
        val density = Density(2.75f, 1.3f)
        val type = aristotleTypography(1.15f)
        val titleLine = with(density) { (type.titleLarge.lineHeight * 36f / 28f).toDp().value }
        // Material's minimum interactive size makes the 32 dp chip a 48 dp layout row (§4, Q67): head = 12 + title + 48 + 4.
        val chipRow = maxOf(48f, with(density) { type.labelLarge.lineHeight.toDp().value })
        val head = 12f + titleLine + chipRow + 4f
        // The head, the bottom bar (80 dp) and one notice (48 dp) leave this much for the list in a 490 dp tall window.
        val list = 490f - head - 80f - 48f
        assertTrue("head $head dp leaves $list dp for the list", head <= 130f && list >= 200f)
    }
}
