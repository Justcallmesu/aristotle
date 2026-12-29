package io.github.justcallmesu.aristotle.ui.pcs

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.PcName
import io.github.justcallmesu.aristotle.data.PcView
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.data.StoredPcInfo
import io.github.justcallmesu.aristotle.ui.theme.aristotleTypography
import java.awt.Font
import java.awt.font.FontRenderContext
import kotlin.math.ceil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** MP6c: the MP6 review's minors and nits (docs/multi-pc/runs/MP6/review-report.md). */
class Mp6cSweepTest {
    private val chip = PcUi.source("ui/pcs/PcChip.kt")
    private val sheet = PcUi.source("ui/pcs/SwitchSheet.kt")
    private val dialogs = PcUi.source("ui/pcs/PcDialogs.kt")
    private val banner = PcUi.source("ui/pcs/PcRemovedBanner.kt")
    private val settings = PcUi.source("ui/settings/SettingsPcs.kt")
    private val model = PcUi.source("ui/pcs/PcModel.kt")
    private val en = PcUi.strings("values")
    private val id = PcUi.strings("values-in")

    private fun text(strings: Map<String, String>, key: String, vararg args: String): String {
        var out = strings.getValue(key).replace("\\'", "'")
        args.forEachIndexed { i, a -> out = out.replace("%${i + 1}\$s", a) }
        return out
    }

    // ---- MINOR 1 / 8: TalkBack reads the full name, with the suffix for namesakes ---------------------------------------

    @Test
    fun aLongNameIsCutOnScreenButTheEntryAndTheLabelKeepItWhole() {
        val long = "workstation-in-the-attic-of-the-old-house"
        assertEquals(41, long.length)
        val entries = PcUi.entries(PcUi.stored("pc1", "192.168.1.5"), names = mapOf("pc1" to PcName(server = long)))
        val entry = entries.single()
        assertEquals(long.take(32) + "…", entry.name)
        assertEquals(long, entry.fullName)
        val label = PcLabels.of(entries).getValue("pc1")
        assertEquals(long.take(32) + "…", label.name)
        assertEquals(long, label.fullName)
        assertEquals(long, label.fullText)
    }

    @Test
    fun theFullTextOfANamesakeKeepsItsSuffix() {
        val entries = PcUi.entries(
            PcUi.stored("a", "10.0.0.1", PcUi.pin("4F2A")), PcUi.stored("b", "10.0.0.2", PcUi.pin("77D1")),
            names = mapOf("a" to PcName(server = "box"), "b" to PcName(server = "box")),
        )
        assertEquals("box · 4F2A", PcLabels.of(entries).getValue("a").fullText)
    }

    @Test
    fun chipSheetSettingsAndBannerSpeakTheFullNameWithTheSuffix() {
        assertTrue(chip.contains("internal fun PcLabel.spoken(): String"))
        assertTrue(chip.contains("if (suffix == null) fullName else stringResource(R.string.pc_fingerprint_spoken, fullName, suffix)"))
        assertTrue("chip", chip.contains("val spoken = label.spoken()"))
        assertTrue("sheet row", sheet.contains("val spoken = label.spoken()"))
        assertTrue("settings row", settings.contains("val spoken = label.spoken()"))
        // MINOR 8: every TalkBack label of a Settings row uses the spoken form, never the bare (cut) name.
        for (key in listOf("pc_actions_show", "pc_rename_for", "pc_pair_again_for", "pc_unpair_for")) {
            assertTrue("$key spoken", settings.contains("R.string.$key, spoken"))
            assertFalse("$key must not use the cut name", settings.contains("R.string.$key, label.name"))
        }
        assertTrue("the row's name text is read in full", settings.contains("semantics { contentDescription = spoken }"))
        // The Unpair dialog's title and text are read with the uncut name.
        assertTrue(settings.contains("spokenName = label.fullText"))
        assertTrue(dialogs.contains("contentDescription = titleSpoken"))
        // The banner: cut on screen, full for TalkBack.
        assertTrue(banner.contains("PcRemovedRules.title(removed.reason), PcNameRules.clean(removed.name)"))
        assertTrue(banner.contains("contentDescription = titleSpoken"))
        assertTrue(PcUi.source("ui/sessions/SessionsScreen.kt").contains("nowOnFull = pcs.activeFullLabel"))
    }

    // ---- MINOR 2: the Unpair text ---------------------------------------------------------------------------------------

    @Test
    fun otherPcsStayPairedIsSaidOnlyWhenAnotherPcStays() {
        assertEquals(R.string.pc_unpair_text, UnpairRules.textRes(UnpairNext.Switches("b")))
        assertEquals(R.string.pc_unpair_text, UnpairRules.textRes(UnpairNext.Stays("b")))
        assertEquals("the last PC has no other PCs", R.string.pc_unpair_text_last, UnpairRules.textRes(UnpairNext.Last))
        assertEquals("while the next PC is looked up nothing is claimed", R.string.pc_unpair_text_last, UnpairRules.textRes(null))
        assertTrue(en.getValue("pc_unpair_text").contains("other PCs stay paired"))
        assertFalse(en.getValue("pc_unpair_text_last").contains("other PCs"))
        assertTrue(id.getValue("pc_unpair_text").contains("PC Anda yang lain tetap tersandingkan"))
        assertFalse(id.getValue("pc_unpair_text_last").contains("yang lain"))
        assertTrue(dialogs.contains("UnpairRules.textRes(next), name"))
    }

    // ---- MINOR 3: the sheet row's second line is measured and wraps ------------------------------------------------------

    private val regular: Font by lazy { Font.createFont(Font.TRUETYPE_FONT, PcUi.main("res/font/atkinson_next_regular.ttf")) }

    private fun widthDp(text: String, style: TextStyle, density: Density): Float = with(density) {
        val dp = style.fontSize.toDp().value
        val tracking = style.letterSpacing.toDp().value * text.length
        regular.deriveFont(dp).getStringBounds(text, FontRenderContext(null, true, true)).width.toFloat() + tracking
    }

    /** The sheet's text column on 393 dp: screen − 2×16 (group padding) − 2×16 (row padding) − 24 (radio) − 16 (gap) − … as the review measured it: 309 dp. */
    private val columnDp = 309f

    @Test
    fun theSheetRowLineMeasuredAtLargeTextNeedsMoreThanOneLineSoItWrapsInsteadOfCuttingTheStateWord() {
        val lines = listOf(
            text(en, "pc_row_active", text(en, "sessions_via_tailscale", "100.74.61.96"), text(en, "pc_state_connected")),
            text(en, "pc_row_active", text(en, "sessions_via_wifi", "192.168.100.142"), text(en, "pc_state_connected")),
            text(en, "pc_row_active", text(en, "sessions_via_tailscale", "[fd7a:115c:a1e0::1]"), text(en, "pc_state_connected")),
            text(en, "pc_row_used", "100.74.61.96", "2 hours ago"),
            text(id, "pc_row_active", text(id, "sessions_via_tailscale", "100.74.61.96"), text(id, "pc_state_connected")),
            text(id, "pc_row_active", text(id, "sessions_via_wifi", "192.168.100.142"), text(id, "pc_state_connected")),
            text(id, "pc_row_active", text(id, "sessions_via_tailscale", "[fd7a:115c:a1e0::1]"), text(id, "pc_state_connected")),
            text(id, "pc_row_used", "100.74.61.96", "2 jam yang lalu"),
            text(id, "pc_row_used", "192.168.100.142", "kemarin"),
        )
        var widest = 0f
        var needsMore = false
        val rows = StringBuilder()
        for (appScale in listOf(1f, 1.15f)) {
            val style = aristotleTypography(appScale).bodyMedium
            for (fontScale in listOf(1f, 1.3f)) {
                val density = Density(2.75f, fontScale)
                for (line in lines) {
                    val width = widthDp(line, style, density)
                    val needed = ceil(width / columnDp).toInt()
                    if (needed > 1) needsMore = true
                    widest = maxOf(widest, width)
                    rows.append("app $appScale × font $fontScale: ${width.toInt()} dp, $needed line(s): $line\n")
                    // One extra line for the break at a word boundary: the state word is never cut by the cap.
                    assertTrue("app $appScale × font $fontScale needs ${needed + 1} lines of $width dp: $line", needed + 1 <= SwitchSheetRules.LINE_MAX_LINES)
                }
            }
        }
        println(rows)
        assertTrue("the review's case: at Large text a line is wider than the $columnDp dp column ($widest dp)", needsMore)
        assertTrue("the line wraps (more than one line allowed)", SwitchSheetRules.LINE_MAX_LINES > 1)
        assertTrue(sheet.contains("maxLines = SwitchSheetRules.LINE_MAX_LINES"))
    }

    // ---- MINOR 4: the dialogs scroll -------------------------------------------------------------------------------------

    // W2b2: the shared dialog scrolls every text slot, so the two dialogs no longer wrap their own.
    @Test
    fun theUnpairAndRenameDialogTextsScroll() {
        assertEquals("neither dialog scrolls itself", 0, Regex("verticalScroll\\(").findAll(dialogs).count())
        val component = PcUi.source("ui/components/FloatingDialog.kt")
        assertTrue(component.contains("Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) { text() }"))
    }

    // ---- MINOR 5: "Offline since" once ------------------------------------------------------------------------------------

    @Test
    fun offlineSinceIsTheChipsAndTheStocksLineDoesNotRepeatIt() {
        val stocks = PcUi.source("ui/stocks/StocksHome.kt")
        assertFalse("the Stocks line must not say it again", stocks.contains("sessions_offline_since"))
        assertTrue("the chip keeps it, as a polite live region", chip.contains("R.string.sessions_offline_since") && chip.contains("statusLive = link is LinkState.Offline"))
        // Retry now and the price time stay in the Stocks offline line.
        val offline = stocks.substringAfter("if (link is LinkState.Offline) {").substringBefore("return@Column")
        assertTrue(offline.contains("R.string.conn_retry_now") && offline.contains("R.string.stocks_prices_as_of"))
    }

    // ---- MINOR 6 / 7: one naming rule, in the data layer -----------------------------------------------------------------

    private fun view(name: PcName?, endpoint: ServerEndpoint = PcUi.lan("192.168.1.5")): PcView =
        PcView.of(StoredPcInfo("pc1", null, listOf(endpoint), endpoint.baseUrl, null, "dev"), "pc1", name)

    @Test
    fun theDataLayerNamesAPcByRenameThenServerNameThenHostWithAnOddPort() {
        assertEquals("mine", view(PcName(server = "little-boy", user = "mine")).name)
        assertEquals("little-boy", view(PcName(server = "little-boy")).name)
        assertEquals("192.168.1.5", view(null).name)
        assertEquals("192.168.1.5:9000", view(null, ServerEndpoint("192.168.1.5", 9000, Network.Lan)).name)
        assertEquals("192.168.1.5", view(null).host)
    }

    @Test
    fun theScreensEntryNameIsThatNameCutAndNothingElse() {
        val long = "n".repeat(40)
        val views = PcView.build(listOf(PcUi.stored("pc1", "192.168.1.5"), PcUi.stored("pc2", "10.0.0.2")), mapOf("pc1" to PcName(server = long)), "pc1")
        val entries = PcEntries.of(views)
        for ((view, entry) in views.zip(entries)) {
            assertEquals(PcNameRules.display(view.name), entry.name)
            assertEquals(PcNameRules.clean(view.name), entry.fullName)
        }
        assertEquals("a nameless PC is called by its host here too", "10.0.0.2", entries[1].name)
        assertEquals("pc1", entries[0].pcId)
    }

    @Test
    fun noScreenKeepsItsOwnCopyOfTheRuleAndTheNotificationReadsTheDataLayersName() {
        assertFalse("the UI's own copy is gone", model.contains("known?.shown") || model.contains("fun build(") || model.contains("fun host(info"))
        assertFalse(PcUi.source("ui/AristotleApp.kt").contains("PcEntries.build"))
        val service = PcUi.source("background/LinkService.kt")
        assertTrue(service.contains("container.pcSwitcher.pcs"))
        assertTrue(service.contains("pcs.firstOrNull { it.pcId == p.pcId }?.name"))
        assertFalse("not the bare stored name", service.contains("pcNames.of("))
    }

    @Test
    fun theBannerNameIsCutAt32ForTheScreen() {
        assertTrue(banner.contains("val name = PcNameRules.display(removed.name)"))
        assertTrue(banner.contains("PcRemovedRules.title(removed.reason), name)"))
        assertEquals("x".repeat(32) + "…", PcNameRules.display("x".repeat(64)))
    }

    // ---- nits ------------------------------------------------------------------------------------------------------------

    @Test
    fun pairAgainOnTheBannerKeepsItsVisibleLabelAndNamesThePcAsTheActionLabel() {
        assertTrue(banner.contains("semantics { onClick(label = pairAgain, action = null) }"))
        assertFalse("contentDescription would replace the visible label", banner.contains("contentDescription = pairAgain"))
        assertTrue(banner.contains("Text(stringResource(R.string.conn_pair_again))"))
    }

    @Test
    fun theIndonesianConnectingWordIsTheVisibleOne() {
        assertEquals("Menghubungkan…", id["pair_connecting"])
        assertEquals("menghubungkan", id["pc_state_connecting"])
        assertEquals(id.getValue("pair_connecting").removeSuffix("…").lowercase(), id["pc_state_connecting"])
    }

    @Test
    fun theLastPasangStemsAreSandingkan() {
        for (key in listOf("settings_fingerprint_body", "repair_note")) {
            val value = id.getValue(key)
            assertFalse("$key still has a pasang stem: $value", value.contains("asang", ignoreCase = true))
            assertTrue("$key: $value", value.contains("nyanding") || value.contains("sanding"))
        }
        assertTrue(id.getValue("settings_fingerprint_body").contains("menyandingkan"))
        assertEquals(PcUi.placeholders(en.getValue("repair_note")), PcUi.placeholders(id.getValue("repair_note")))
    }

    @Test
    fun noRevokeCommandIsShownWhenNoDeviceIdIsKnown() {
        assertEquals(R.string.pc_unpair_knows_no_command, UnpairRules.knowsRes(null))
        assertEquals(R.string.pc_unpair_knows, UnpairRules.knowsRes("dev_1"))
        assertFalse("the sentence without a command does not end with a colon", en.getValue("pc_unpair_knows_no_command").endsWith(":"))
        assertFalse(id.getValue("pc_unpair_knows_no_command").endsWith(":"))
        assertTrue(en.getValue("pc_unpair_knows").endsWith(":") && id.getValue("pc_unpair_knows").endsWith(":"))
        assertTrue(dialogs.contains("if (deviceId != null) {"))
        assertNull("a PC without a device id has none", PcUi.entries(PcUi.stored("pc1", "10.0.0.1", device = null)).single().deviceId)
    }

    @Test
    fun theUnpairConfirmSurvivesRotationAndShowsProgressWhileTheNextPcIsLookedUp() {
        assertTrue(settings.contains("var unpairId by rememberSaveable { mutableStateOf<String?>(null) }"))
        assertFalse("no unsaveable plan object", settings.contains("UnpairPlan"))
        assertTrue(settings.contains("LaunchedEffect(unpairId)"))
        assertTrue(dialogs.contains("if (next == null) LookupProgress() else Text(unpairNextText(next))"))
        assertTrue("Unpair waits for the answer", dialogs.contains("enabled = next != null"))
    }

    @Test
    fun theRenameCounterCountsCodePointsLikeTheCut() {
        val emoji = "\uD83D\uDDA5".repeat(10)
        assertEquals(10, RenameRules.count(emoji))
        assertEquals(PcNameRules.MAX, RenameRules.count(RenameRules.limit(emoji.repeat(5))))
    }

    @Test
    fun lastUsedIsNeverInTheFutureAndIsFormattedInTheAppLanguage() {
        val now = 1_000_000_000_000L
        assertEquals("a clock set back is clamped", now, RelativeTimes.clamp(now + 5 * 60_000, now))
        assertEquals(AgoSpan.Now, RelativeTimes.span(now + 5 * 60_000, now))
        assertEquals(AgoSpan.Now, RelativeTimes.span(now - 20_000, now))
        assertEquals(AgoSpan.Minutes(2), RelativeTimes.span(now - 2 * 60_000, now))
        assertEquals(AgoSpan.Hours(2), RelativeTimes.span(now - 2 * 3_600_000L, now))
        assertEquals(AgoSpan.Yesterday, RelativeTimes.span(now - 30 * 3_600_000L, now))
        assertEquals(AgoSpan.Days(3), RelativeTimes.span(now - 3 * 86_400_000L, now))
        assertEquals(AgoSpan.Weeks(2), RelativeTimes.span(now - 15 * 86_400_000L, now))
        assertEquals(AgoSpan.Months(3), RelativeTimes.span(now - 100 * 86_400_000L, now))
        assertEquals(AgoSpan.Years(2), RelativeTimes.span(now - 800 * 86_400_000L, now))
        assertTrue("the app's locale (the configuration's, observable), not the system's", sheet.contains("RelativeTimes.ago(used, now, currentLocale())"))
        assertTrue(PcUi.source("ui/stocks/StocksHome.kt").contains("LocalConfiguration.current.locales[0]"))
        assertFalse(sheet.contains("DateUtils"))
    }
}
