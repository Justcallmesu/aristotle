package io.github.justcallmesu.aristotle.ui.pcs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** MP6 strings: every new key is in English and Indonesian with the same placeholders; the "sandingkan" stem (P10). */
class PcStringsTest {
    private val en = PcUi.strings("values")
    private val id = PcUi.strings("values-in")

    /** New key to its placeholders. */
    private val keys = mapOf(
        "pc_switch_title" to "", "pc_switch_description" to "%1\$s %2\$s", "pc_state_connected" to "", "pc_state_offline" to "",
        "pc_state_connecting" to "", "pc_status_via_tailscale" to "", "pc_status_via_wifi" to "", "pc_fingerprint_spoken" to "%1\$s %2\$s",
        "pc_row_active" to "%1\$s %2\$s", "pc_row_used" to "%1\$s %2\$s", "pc_row_never" to "%1\$s", "pc_row_spoken" to "%1\$s %2\$s",
        "pc_switch_add" to "", "pc_max" to "%1\$d", "pc_switch_unavailable" to "", "pc_switch_missing" to "", "settings_pcs_header" to "",
        "pc_tag_active" to "", "pc_actions_show" to "%1\$s", "pc_state_expanded" to "", "pc_state_collapsed" to "", "pc_rename" to "",
        "pc_rename_for" to "%1\$s", "pc_pair_again_for" to "%1\$s", "pc_unpair_for" to "%1\$s", "pc_settings_scope" to "%1\$s",
        "pc_rename_title" to "", "pc_rename_field" to "", "pc_rename_hint" to "%1\$s", "pc_rename_hint_address" to "",
        "pc_rename_counter" to "%1\$d %2\$d", "pc_rename_counter_description" to "%1\$d %2\$d", "pc_rename_save" to "",
        "pc_unpair_title" to "%1\$s", "pc_unpair_text" to "%1\$s", "pc_unpair_next" to "%1\$s", "pc_unpair_stays" to "%1\$s",
        "pc_unpair_last" to "", "pc_unpair_log_cleared" to "", "pc_banner_title" to "%1\$s", "pc_banner_body" to "%1\$s", "pc_banner_dismiss" to "",
        // MP6b: P18, P21, P22.
        "pc_banner_title_unreadable" to "%1\$s", "pair_message_wrong_pc" to "%1\$s %2\$s", "pc_replace_several" to "%1\$s",
        // MPF item 4: the namesake dialog's title.
        "pc_replace_title_several" to "%1\$s",
        // MP6c: the Unpair text split (MINOR 2, NIT 12).
        "pc_unpair_text_last" to "%1\$s", "pc_unpair_knows" to "%1\$s", "pc_unpair_knows_no_command" to "%1\$s",
    )

    @Test
    fun everyNewKeyIsInBothLanguagesWithTheSamePlaceholders() {
        for ((key, expected) in keys) {
            for ((locale, text) in listOf("values" to en[key], "values-in" to id[key])) {
                assertFalse("$locale $key is missing or blank", text.isNullOrBlank())
            }
            val want = Regex("%\\d\\$[sd]").findAll(expected).map { it.value }.toList()
            assertEquals("$key (en)", want, PcUi.placeholders(en.getValue(key)))
            assertEquals("$key (id)", want, PcUi.placeholders(id.getValue(key)))
        }
    }

    @Test
    fun noNewKeyIsAnEnglishCopyInTheIndonesianFileExceptWordsThatAreTheSameInBoth() {
        val same = setOf("pc_state_offline", "pc_row_active", "pc_row_spoken", "pc_rename_counter")
        for (key in keys.keys - same) assertTrue("$key was not translated: ${id[key]}", id[key] != en[key])
    }

    @Test
    fun everyMp6KeyTheCodeUsesExistsInBothFiles() {
        val used = mutableSetOf<String>()
        for (path in listOf("ui/pcs/PcChip.kt", "ui/pcs/SwitchSheet.kt", "ui/pcs/PcDialogs.kt", "ui/pcs/PcRemovedBanner.kt", "ui/pcs/PcModel.kt", "ui/settings/SettingsPcs.kt")) {
            Regex("R\\.string\\.(\\w+)").findAll(PcUi.source(path)).forEach { used += it.groupValues[1] }
        }
        assertTrue(used.isNotEmpty())
        for (key in used) {
            assertNotNull("en $key", en[key])
            assertNotNull("id $key", id[key])
        }
    }

    @Test
    fun everyNewKeyIsUsed() {
        val code = PcUi.main("java").walkTopDown().filter { it.extension == "kt" }.joinToString("\n") { it.readText() }
        for (key in keys.keys) assertTrue("$key is not used", code.contains("R.string.$key"))
    }

    @Test
    fun theIndonesianPairAgainStringsUseTheSandingkanStem() {
        assertEquals("Sandingkan lagi", id["settings_repair"])
        assertEquals("Sandingkan lagi", id["repair_title"])
        assertTrue(id.getValue("update_failed_certificate").contains("Sandingkan lagi"))
        for (key in listOf("settings_repair", "repair_title", "update_failed_certificate")) assertFalse("$key still says pasangkan", id.getValue(key).contains("asangkan"))
        assertFalse("no \"Pasangkan\" is left in the file", id.values.any { it.contains("Pasangkan") })
        assertTrue(id.getValue("pc_pair_again_for").startsWith("Sandingkan lagi"))
        assertEquals(id["conn_pair_again"], id["settings_repair"])
        // English stays "Pair again".
        assertEquals("Pair again", en["settings_repair"])
        assertEquals("Pair again", en["repair_title"])
    }

    @Test
    fun theStringsTheSettingsPageReplacedAreGone() {
        for (key in listOf("settings_repair_body", "settings_unpair", "settings_unpair_body", "settings_unpair_title", "settings_unpair_text")) {
            assertEquals("en $key", null, en[key])
            assertEquals("id $key", null, id[key])
        }
        assertNotNull(en["settings_unpair_confirm"])
        assertNotNull(id["settings_unpair_confirm"])
    }

    @Test
    fun theBannerAndUnpairWordsMatchDesignMd() {
        assertEquals("%1\$s removed this phone", en["pc_banner_title"])
        assertEquals("You're now on %1\$s.", en["pc_banner_body"]!!.replace("\\'", "'"))
        assertEquals("Switch PC", en["pc_switch_title"])
        assertEquals("Switch PC. Current: %1\$s, %2\$s", en["pc_switch_description"])
        assertEquals("Unpair %1\$s?", en["pc_unpair_title"])
        assertEquals("Aristotle then switches to %1\$s.", en["pc_unpair_next"])
        assertEquals("Aristotle then opens the pair screen.", en["pc_unpair_last"])
        assertEquals("Up to %1\$d PCs", en["pc_max"])
        assertEquals("Active", en["pc_tag_active"])
        assertEquals("Fingerprint, saved addresses and history below belong to %1\$s.", en["pc_settings_scope"])
    }
}
