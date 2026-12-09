package io.github.justcallmesu.aristotle.ui.sessions

import io.github.justcallmesu.aristotle.data.HomeMode
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** RD3b P15: the floating bar's actions per mode, and the Stocks body's own bar gone. */
class HomeBarActionsTest {
    private fun source(path: String): String = File("src/main/java/io/github/justcallmesu/aristotle/$path").readText()

    @Test
    fun chatsKeepsScheduledAndMore() {
        assertEquals(listOf(BarSlot.Scheduled, BarSlot.More), homeBarSlots(HomeMode.Chats, stocksOnline = true))
        assertEquals(listOf(BarSlot.Scheduled, BarSlot.More), homeBarSlots(HomeMode.Chats, stocksOnline = false))
    }

    @Test
    fun stocksHasNewsHoldingsMoreAndAddToWatchlist() {
        assertEquals(listOf(BarSlot.News, BarSlot.Holdings, BarSlot.More, BarSlot.AddToWatchlist), homeBarSlots(HomeMode.Stocks, stocksOnline = true))
    }

    @Test
    fun stocksOffersNoAddToWatchlistWhileTheServerIsUnreachable() {
        assertEquals(listOf(BarSlot.News, BarSlot.Holdings, BarSlot.More), homeBarSlots(HomeMode.Stocks, stocksOnline = false))
    }

    @Test
    fun stocksMoreMenuHoldsAlertsTrackRecordFeesAndSettingsInThatOrder() {
        assertEquals(listOf(StocksMenuEntry.Alerts, StocksMenuEntry.TrackRecord, StocksMenuEntry.Fees, StocksMenuEntry.Settings), StocksMenuEntry.entries)
    }

    @Test
    fun theBarSendsEachSlotToTheSameDestinationAsTheV2StocksBar() {
        val bar = source("ui/sessions/HomeBar.kt")
        assertTrue(bar.contains("BarSlot.News -> BarAction(stringResource(R.string.stocks_news), painterResource(R.drawable.ic_newspaper)) { stocks?.nav?.openNews?.invoke() }"))
        assertTrue(bar.contains("stocks?.nav?.openHoldings?.invoke()"))
        assertTrue(bar.contains("stocks?.onAdd?.invoke()"))
        assertTrue(bar.contains("StocksMenuEntry.Alerts -> nav?.openAlerts?.invoke()"))
        assertTrue(bar.contains("StocksMenuEntry.TrackRecord -> nav?.openTrackRecord?.invoke()"))
        assertTrue(bar.contains("StocksMenuEntry.Fees -> nav?.openFees?.invoke()"))
        assertTrue(bar.contains("StocksMenuEntry.Settings -> nav?.openSettings?.invoke()"))
        assertTrue("the add action is gated by the bar's online flag", bar.contains("homeBarSlots(mode, stocksOnline = stocks?.online == true)"))
    }

    @Test
    fun theStocksBodyHasNoBottomBarAndHandsItsActionsToHome() {
        val body = source("ui/stocks/StocksHome.kt")
        for (gone in listOf("StocksBottomBar", "BottomAppBar", "FloatingActionButton")) assertFalse("StocksHome still has $gone", body.contains(gone))
        assertTrue(body.contains("StocksBarActions(state.reachable, nav, viewModel::openWatchSearch)"))
        assertTrue("it hands the actions over and takes them back", body.contains("barSink?.invoke(bar)") && body.contains("onDispose { barSink?.invoke(null) }"))
    }

    @Test
    fun homeProvidesTheSinkAroundTheStocksBodyAndPassesWhatItGetsToTheBar() {
        val screen = source("ui/sessions/SessionsScreen.kt")
        assertTrue(screen.contains("CompositionLocalProvider(LocalStocksBarSink provides sink) { content() }"))
        assertTrue(screen.contains("private val sink: (StocksBarActions?) -> Unit = { barActions = it }"))
        assertTrue(screen.contains("stocks = stocks?.barActions,"))
    }
}
