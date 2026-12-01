package io.github.justcallmesu.aristotle.ui.sessions

import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.ui.components.ErrorAction
import io.github.justcallmesu.aristotle.ui.components.RetryCue
import io.github.justcallmesu.aristotle.ui.components.TileState
import org.junit.Assert.assertEquals
import org.junit.Test

/** Which words, action, link strip and retry line each session-list error page shows. */
class ConnectionPageSpecTest {
    private fun rows(kind: PageKind) = specOf(kind).path.tiles.map { Triple(it.name, it.status, it.state) }

    private val phone = Triple(R.string.link_phone, R.string.link_ok_connected, TileState.Fine)
    private val answered = Triple(R.string.link_server, R.string.link_ok_answered, TileState.Fine)

    @Test
    fun everyKindHasItsTitleBodyAndAction() {
        val table = mapOf(
            PageKind.HermesDown to Triple(R.string.conn_4503_title, R.string.conn_4503_body, ErrorAction.RetryNow),
            PageKind.HermesUpdated to Triple(R.string.conn_4505_title, R.string.conn_4505_body, ErrorAction.CheckAgain),
            PageKind.CertificateChanged to Triple(R.string.conn_cert_title, R.string.conn_cert_body, ErrorAction.PairAgain),
            PageKind.ListFailed to Triple(R.string.conn_list_title, R.string.conn_list_body, ErrorAction.Retry),
        )
        assertEquals(PageKind.entries.toSet(), table.keys)
        for ((kind, expected) in table) {
            val spec = specOf(kind)
            assertEquals("$kind", expected, Triple(spec.title, spec.body, spec.action))
        }
    }

    @Test
    fun theStripNamesPhoneServerHermesAndWhereTheLinkStopsForEveryKind() {
        assertEquals(listOf(phone, answered, Triple(R.string.link_hermes, R.string.link_not_running, TileState.Failing)), rows(PageKind.HermesDown))
        assertEquals(listOf(false, true), specOf(PageKind.HermesDown).path.cuts)
        assertEquals(
            listOf(phone, Triple(R.string.link_server, R.string.link_stopped, TileState.Failing), Triple(R.string.link_hermes, R.string.link_updated, TileState.Fine)),
            rows(PageKind.HermesUpdated),
        )
        assertEquals(listOf(false, true), specOf(PageKind.HermesUpdated).path.cuts)
        assertEquals(
            listOf(
                Triple(R.string.link_phone, R.string.link_refused, TileState.Fine),
                Triple(R.string.link_server, R.string.link_cert_changed, TileState.Failing),
                Triple(R.string.link_hermes, R.string.link_not_reached, TileState.NotReached),
            ),
            rows(PageKind.CertificateChanged),
        )
        assertEquals(listOf(true, true), specOf(PageKind.CertificateChanged).path.cuts)
        assertEquals(listOf(phone, answered, Triple(R.string.link_hermes, R.string.link_list_failed, TileState.Failing)), rows(PageKind.ListFailed))
        assertEquals(listOf(false, false), specOf(PageKind.ListFailed).path.cuts)
    }

    @Test
    fun onlyHermesDownSaysItRetriesAndItGivesTheIntervalNotACountdown() {
        assertEquals(10, HERMES_DOWN_RETRY_SECONDS)
        assertEquals(RetryCue.Every(10), specOf(PageKind.HermesDown).cue)
        for (kind in PageKind.entries - PageKind.HermesDown) assertEquals("$kind", RetryCue.None, specOf(kind).cue)
    }
}
