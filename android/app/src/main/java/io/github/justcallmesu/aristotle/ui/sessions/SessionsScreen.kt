package io.github.justcallmesu.aristotle.ui.sessions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.HistoryGrouping
import io.github.justcallmesu.aristotle.data.HomeMode
import io.github.justcallmesu.aristotle.data.HistorySort
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.OfflineCause
import io.github.justcallmesu.aristotle.data.ProfileOption
import io.github.justcallmesu.aristotle.data.ProjectFrames
import io.github.justcallmesu.aristotle.ui.components.Block
import io.github.justcallmesu.aristotle.ui.components.RunningSpinner
import io.github.justcallmesu.aristotle.ui.components.SquareIconButton
import io.github.justcallmesu.aristotle.ui.components.reducedMotion
import io.github.justcallmesu.aristotle.ui.pcs.HomePcChip
import io.github.justcallmesu.aristotle.ui.pcs.HomePcSwitcher
import io.github.justcallmesu.aristotle.ui.pcs.PcControl
import io.github.justcallmesu.aristotle.ui.pcs.HomePcs
import io.github.justcallmesu.aristotle.ui.pcs.PcRemovedBanner
import io.github.justcallmesu.aristotle.ui.pcs.PcRemovedRules
import io.github.justcallmesu.aristotle.ui.theme.FieldShape
import io.github.justcallmesu.aristotle.ui.theme.Sizes
import io.github.justcallmesu.aristotle.ui.theme.Spacing
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun SessionsScreen(
    viewModel: SessionsViewModel,
    onPairAgain: () -> Unit,
    onSettings: () -> Unit,
    onOpen: (OpenRequest) -> Unit,
    onScheduled: (ScheduledRequest) -> Unit,
    terminalAvailable: Boolean = false,
    onTerminal: () -> Unit = {},
    whatsNew: (@Composable () -> Unit)? = null,
    pcId: String,
    stocks: HomeStocks? = null,
    pcs: HomePcs,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // The PC status is read only while Home's Chats view is on screen and resumed (Q78); leaving the screen ends it too.
    val chatsShown = stocks?.mode != HomeMode.Stocks
    LifecycleResumeEffect(viewModel, chatsShown) {
        viewModel.homeVisible(chatsShown)
        onPauseOrDispose { viewModel.homeVisible(false) }
    }
    LaunchedEffect(state.open) {
        val request = state.open ?: return@LaunchedEffect
        viewModel.opened()
        onOpen(request)
    }
    SessionsContentView(
        state = state,
        timeText = viewModel::timeText,
        onRetry = viewModel::retry,
        onPairAgain = onPairAgain,
        onSettings = onSettings,
        onScheduled = onScheduled,
        actions = remember(viewModel) { ViewModelListActions(viewModel) },
        terminalAvailable = terminalAvailable,
        onTerminal = onTerminal,
        whatsNew = whatsNew,
        pcId = pcId,
        stocks = stocks,
        pcs = pcs,
    )
    SessionSheets(state, remember(viewModel) { ViewModelSheetActions(viewModel) })
}

/**
 * Home's two views (Q89, Q92): [mode] is the one the floating bar shows as active and the head names, [onMode] remembers the
 * choice; in Stocks mode [body] fills everything under the head (market line, lists). The floating bar carries the Stocks
 * actions: the body hands them over through [LocalStocksBarSink] and Home reads them as [barActions] (P15).
 */
class HomeStocks(
    val mode: HomeMode,
    val onMode: (HomeMode) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    /** What the Stocks body asked the bar to offer; null while the body is not shown. */
    var barActions: StocksBarActions? by mutableStateOf(null)
        private set

    private val sink: (StocksBarActions?) -> Unit = { barActions = it }

    val body: @Composable ColumnScope.() -> Unit = {
        CompositionLocalProvider(LocalStocksBarSink provides sink) { content() }
    }
}

/** What the list screen can ask of its ViewModel. */
interface ListActions {
    fun open(row: SessionRow)
    fun showActions(row: SessionRow)
    fun openProfiles()
    fun openSearch()
    fun search(query: String)
    fun closeSearch()
    fun loadMore()
    fun retryHistory()
    fun refresh()
    fun newSession()
    fun messageShown()
    fun openView()
    fun toggleProject(projectId: String)
    fun moreInProject(projectId: String)
    fun moveProject(projectId: String, by: Int)
    fun resetProjectOrder()
    fun retryProjects()
}

private class ViewModelListActions(private val vm: SessionsViewModel) : ListActions {
    override fun open(row: SessionRow) = vm.open(row)
    override fun showActions(row: SessionRow) = vm.showActions(row)
    override fun openProfiles() = vm.openProfiles()
    override fun openSearch() = vm.openSearch()
    override fun search(query: String) = vm.search(query)
    override fun closeSearch() = vm.closeSearch()
    override fun loadMore() = vm.loadMore()
    override fun retryHistory() = vm.retryHistory()
    override fun refresh() = vm.refresh()
    override fun newSession() = vm.newSession()
    override fun messageShown() = vm.messageShown()
    override fun openView() = vm.openView()
    override fun toggleProject(projectId: String) = vm.toggleProject(projectId)
    override fun moreInProject(projectId: String) = vm.moreInProject(projectId)
    override fun moveProject(projectId: String, by: Int) = vm.moveProject(projectId, by)
    override fun resetProjectOrder() = vm.resetProjectOrder()
    override fun retryProjects() = vm.retryProjects()
}

private class ViewModelSheetActions(private val vm: SessionsViewModel) : SheetActions {
    override fun closeProfiles() = vm.closeProfiles()
    override fun retryProfiles() = vm.openProfiles()
    override fun selectProfile(option: ProfileOption) = vm.selectProfile(option)
    override fun closeActions() = vm.closeActions()
    override fun togglePin(row: SessionRow) = vm.togglePin(row)
    override fun startRename(row: SessionRow) = vm.startRename(row)
    override fun cancelRename() = vm.cancelRename()
    override fun rename(title: String) = vm.rename(title)
    override fun closeView() = vm.closeView()
    override fun setGrouping(grouping: HistoryGrouping) = vm.setGrouping(grouping)
    override fun setSort(sort: HistorySort) = vm.setSort(sort)
}

/** The "Scheduled" page for the listed [profile] (null = the launch profile), named [label] on the page. */
data class ScheduledRequest(val profile: String?, val label: String?)

/**
 * Home (v3, design.md §5): a head (`displaySmall` mode name, search, profile avatar), up to two notices, then in a scrolling
 * list three blocks (the PC block with New chat, Live now, History), and the floating bar over it (Chats, Stocks, Scheduled, More).
 */
@Composable
fun SessionsContentView(
    state: SessionsUiState,
    timeText: (Long) -> String,
    onRetry: () -> Unit,
    onPairAgain: () -> Unit,
    onSettings: () -> Unit,
    actions: ListActions,
    onScheduled: (ScheduledRequest) -> Unit = {},
    terminalAvailable: Boolean = false,
    onTerminal: () -> Unit = {},
    whatsNew: (@Composable () -> Unit)? = null,
    pcId: String,
    stocks: HomeStocks? = null,
    pcs: HomePcs,
) {
    val address = state.address?.hostForUrl.orEmpty()
    val snackbar = remember { SnackbarHostState() }
    val message = state.message?.let { sessionsMessage(it) }
    LaunchedEffect(state.message) {
        if (message != null) {
            snackbar.showSnackbar(message)
            actions.messageShown()
        }
    }
    // Edge-to-edge (D8): the surface runs under both system bars; the floating bar (or, while searching, the list) takes the
    // navigation bar inset.
    val bottom = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)
    val navBottom = bottom.asPaddingValues().calculateBottomPadding()
    val barSpace = Sizes.barClearance + navBottom
    val page = pageFor(state)
    val showBar = !state.searching
    val stocksShown = stocks != null && stocks.mode == HomeMode.Stocks && !state.searching
    // One host for the Switch PC sheet (design.md §5): the name button, the chip line and the error pages' chip all open it, so an
    // open sheet survives the list <-> error-page flips.
    HomePcSwitcher(pcs, state.link, address, timeText) { control ->
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Box(Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
                    if (state.searching) {
                        SearchHead(state.query, actions)
                    } else {
                        // Chats has the PC block's name button; Stocks and the error pages keep the v2 PC chip line under the title.
                        HomeHead(state, actions, control, stocksMode = stocksShown, chipLine = stocksShown || page != null)
                        // Q157: under the head, on Chats and Stocks alike; a second removal replaces the first.
                        RemovedBanner(pcs)
                    }
                    if (stocksShown) {
                        // A link that waits for the user keeps its notice and action in Stocks mode too (a saved mode never
                        // hides it); the stocks under it still load whenever the server answers.
                        noticeFor(state.link)?.let { ConnectionNotice(it, onRetry, onPairAgain) }
                        // The Stocks body's own bar is gone (P15): the floating bar carries its actions.
                        Column(Modifier.weight(1f).padding(bottom = barSpace).consumeWindowInsets(bottom)) { stocks.body(this) }
                    } else {
                        if (page == null) {
                            val offline = state.link as? LinkState.Offline
                            val compatibility = compatibilityText(pcId)
                            offline?.let { OfflineNotice(it, address, state.listedAt, onRetry) }
                            compatibility?.let { CompatibilityNotice(it) }
                            if (showWhatsNewNotice(offline = offline != null, incompatible = compatibility != null)) whatsNew?.invoke()
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth().then(if (showBar) Modifier else Modifier.windowInsetsPadding(bottom))) {
                            if (page != null) {
                                Box(Modifier.fillMaxSize().padding(bottom = if (showBar) barSpace else 0.dp)) {
                                    ConnectionPage(page.kind, page.details, address, onRetry, onPairAgain)
                                }
                            } else {
                                val pcBlock: (@Composable () -> Unit)? = if (state.searching) null else {
                                    { PcBlockHost(state, address, timeText, actions, control) }
                                }
                                ListBody(state, pcs.activeLabel ?: address, actions, pcBlock, bottomPadding = if (showBar) barSpace else 0.dp)
                            }
                        }
                    }
                }
                if (showBar) {
                    HomeFloatingBar(
                        mode = stocks?.mode ?: HomeMode.Chats,
                        withModes = stocks != null,
                        onMode = { stocks?.onMode?.invoke(it) },
                        // T18: the listed profile's Hermes cron jobs.
                        onScheduled = { onScheduled(ScheduledRequest(state.profile, state.profileName)) },
                        menuEntries = homeMenuEntries(terminalAvailable),
                        onEntry = { entry ->
                            when (entry) {
                                ListMenuEntry.Scheduled -> onScheduled(ScheduledRequest(state.profile, state.profileName))
                                ListMenuEntry.Terminal -> onTerminal()
                                ListMenuEntry.Settings -> onSettings()
                            }
                        },
                        stocks = stocks?.barActions,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                            .padding(start = Spacing.barInset, end = Spacing.barInset, bottom = Spacing.barBottom),
                    )
                }
                SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = if (showBar) barSpace else navBottom))
            }
        }
    }
}

private class Page(val kind: PageKind, val details: String)

/** design.md §5: Hermes down / updated and a changed certificate replace the list; everything else keeps it. */
private fun pageFor(state: SessionsUiState): Page? = when (val link = state.link) {
    is LinkState.HermesDown -> Page(PageKind.HermesDown, link.details)
    is LinkState.HermesUpdated -> Page(PageKind.HermesUpdated, link.details)
    is LinkState.Offline -> if (link.cause == OfflineCause.CertificateChanged) Page(PageKind.CertificateChanged, link.details) else null
    is LinkState.Online -> state.listProblem?.let { Page(PageKind.ListFailed, it) }
    else -> null
}

/** The PC block with this screen's state: readings, the two chevrons' open state and New chat. */
@Composable
private fun PcBlockHost(state: SessionsUiState, address: String, timeText: (Long) -> String, actions: ListActions, control: PcControl) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var limitsExpanded by rememberSaveable { mutableStateOf(false) }
    val online = state.link is LinkState.Online
    // Q83: the Claude limits, only with data (no loading text); the clock is read again whenever the reading changes.
    val limits = state.limits.takeIf { it.shown(System.currentTimeMillis()) }?.usage
    val readings = PcBlockReadings(
        status = state.pcStatus.shown,
        address = if (online) pcLineText(state.link, address) else "",
        asOf = if (online) null else state.pcStatus.fetchedAtMillis?.let(timeText),
        limits = limits,
    )
    val newChat = NewChat(
        enabled = newChatEnabled(state.link, creating = state.creating),
        busy = state.creating,
        onClick = actions::newSession,
    )
    PcBlock(
        control = control,
        readings = readings,
        expanded = expanded,
        onToggle = { expanded = !expanded },
        limitsExpanded = limitsExpanded,
        onLimitsToggle = { limitsExpanded = !limitsExpanded },
        newChat = newChat,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListBody(state: SessionsUiState, pcName: String, actions: ListActions, pcBlock: (@Composable () -> Unit)?, bottomPadding: Dp) {
    val items = state.items
    // The spinner and the line are live work (§4): only while the link is on its way or the list is being read.
    val loading = state.link.let { it == LinkState.Idle || it == LinkState.Connecting || it is LinkState.Online }
    val column = @Composable { HomeList(state, items, pcName, loading, actions, pcBlock, bottomPadding) }
    if (items.isNullOrEmpty()) column() else PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = actions::refresh, modifier = Modifier.fillMaxSize()) { column() }
}

/**
 * The list under the head: the PC block first (not while searching), then Live now and History as blocks 6 dp apart, inset 8 dp.
 * History is one block drawn in slices ([BlockSlice]), so it can page. The last row scrolls clear of the floating bar.
 */
@Composable
private fun HomeList(
    state: SessionsUiState,
    items: List<SessionListItem>?,
    pcName: String,
    loading: Boolean,
    actions: ListActions,
    pcBlock: (@Composable () -> Unit)?,
    bottomPadding: Dp,
) {
    val list = rememberLazyListState()
    val home = remember(items, state.ledger) { items?.let { homeList(it).let { home -> if (state.ledger != null) home.copy(ledger = state.ledger) else home } } }
    LoadMoreAtTheEnd(list, home?.ledger.orEmpty(), state.searching, actions::loadMore)
    LazyColumn(
        state = list,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.blockGutter, end = Spacing.blockGutter, top = Spacing.blockGap, bottom = bottomPadding),
    ) {
        if (pcBlock != null) item(key = "pc-block") { Box(Modifier.padding(bottom = Spacing.blockGap)) { pcBlock() } }
        when {
            home == null -> if (state.link !is LinkState.Offline) item(key = "connecting") { Block { ConnectingBody(pcName, loading) } }
            items.isNullOrEmpty() -> item(key = "empty") { Block { EmptyBody() } }
            else -> {
                if (home.live.isNotEmpty()) {
                    item(key = "live-now") { LiveNowBlock(home.live, state.staleAt, actions, Modifier.padding(bottom = Spacing.blockGap)) }
                }
                itemsIndexed(home.ledger, key = { _, item -> ledgerKey(item) }) { index, item ->
                    BlockSlice(first = index == 0, last = index == home.ledger.lastIndex) { LedgerItemContent(item, state.staleAt, actions) }
                }
            }
        }
    }
}

@Composable
private fun LedgerItemContent(item: LedgerItem, staleAt: String?, actions: ListActions) {
    val gutter = Spacing.blockPadding
    when (item) {
        is LedgerItem.Header -> LedgerHeader(item)
        is LedgerItem.Row -> HistoryRow(item.row, staleAt, actions)
        is LedgerItem.Footer -> HistoryFooter(item.end, actions::loadMore, actions::retryHistory)
        LedgerItem.NoMatch -> QuietLine(stringResource(R.string.sessions_search_none), gutter)
        is LedgerItem.ViewBar -> ViewBarRow(item, actions::openView)
        is LedgerItem.StatusHeader -> SectionHeader(statusLabel(item.bucket), gutter = gutter)
        is LedgerItem.ProjectHeader -> ProjectHeaderRow(item, actions)
        is LedgerItem.ProjectFooter -> ProjectFooterRow(item, actions)
        LedgerItem.ProjectsLoading -> QuietLine(stringResource(R.string.sessions_projects_loading), gutter)
        LedgerItem.ProjectsFailed -> ProjectsFailedRow(actions::retryProjects)
        LedgerItem.ProjectsEmpty -> QuietLine(stringResource(R.string.sessions_projects_empty), gutter)
        LedgerItem.ProjectsCapped -> QuietLine(stringResource(R.string.sessions_projects_capped, ProjectFrames.SESSION_LIMIT), gutter)
    }
}

/**
 * Home's head (design.md §5): the current mode's name in `displaySmall`, a filled search button (Chats only) and the profile
 * avatar. [chipLine]: the v2 PC chip line under the title, on Stocks and on the error pages (Chats has the PC block's name button).
 */
@Composable
private fun HomeHead(
    state: SessionsUiState,
    actions: ListActions,
    control: PcControl,
    stocksMode: Boolean,
    chipLine: Boolean,
) {
    val titleStart = Spacing.blockGutter + Spacing.blockPadding
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = titleStart, end = Spacing.blockGutter, top = Spacing.s),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            Text(
                text = stringResource(if (stocksMode) R.string.home_mode_stocks else R.string.home_mode_chats),
                style = MaterialTheme.typography.displaySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            if (!stocksMode) {
                SquareIconButton(
                    icon = painterResource(R.drawable.ic_search),
                    label = stringResource(R.string.sessions_search),
                    onClick = actions::openSearch,
                    enabled = state.items != null,
                )
            }
            state.profileName?.let {
                ProfileAvatarButton(name = it, enabled = state.link is LinkState.Online, onClick = actions::openProfiles)
            }
        }
        if (chipLine) HomePcChip(control, Modifier.padding(start = titleStart, end = Spacing.blockGutter, bottom = Spacing.xs))
    }
}

/**
 * Q157 banner under the head ([PcRemovedBanner]). Only a PC that took this phone off or whose pairing was unreadable is news
 * ([PcRemovedRules.shown]); the user's own Unpair clears the notice at once. "Pair again" opens the pair form (the removed PC's
 * settings went with it, MP4), then the banner goes.
 */
@Composable
private fun RemovedBanner(pcs: HomePcs) {
    val removed = pcs.removed
    val news = PcRemovedRules.shown(removed)
    LaunchedEffect(removed) { if (removed != null && news == null) pcs.actions.dismissRemoved() }
    if (news != null) {
        PcRemovedBanner(
            removed = news,
            nowOn = pcs.activeLabel,
            nowOnFull = pcs.activeFullLabel,
            onPairAgain = { pcs.actions.pairAgainRemoved(news) },
            onDismiss = pcs.actions::dismissRemoved,
        )
    }
}

/** "100.74.61.96 · via Tailscale" and its Wi-Fi twin; the bare address while the link is not online (the detail lines' address). */
@Composable
private fun pcLineText(link: LinkState, address: String): String = when {
    link is LinkState.Online && link.endpoint.network == Network.Tailscale -> stringResource(R.string.sessions_via_tailscale, address)
    link is LinkState.Online -> stringResource(R.string.sessions_via_wifi, address)
    else -> address
}

/** Search mode replaces the head: back, then a filled search field (§5.1 field: FieldShape, surfaceContainerHigh). */
@Composable
private fun SearchHead(query: String, actions: ListActions) {
    val colors = MaterialTheme.colorScheme
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = Sizes.topBarHeight).padding(start = Spacing.xs, end = Spacing.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = actions::closeSearch) {
                Icon(painter = painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.sessions_search_close), tint = colors.onSurfaceVariant)
            }
            SearchField(query, actions, Modifier.weight(1f))
        }
        Text(
            text = stringResource(R.string.sessions_search_scope),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(start = Spacing.listGutter, end = Spacing.listGutter, bottom = Spacing.s),
        )
    }
}

/** Filters the titles loaded on this phone (the relay has no search); focused = 2 dp primary ring (§4). */
@Composable
private fun SearchField(query: String, actions: ListActions, modifier: Modifier = Modifier) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    var focused by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.sessions_search)
    Surface(
        shape = FieldShape,
        color = colors.surfaceContainerHigh,
        border = if (focused) BorderStroke(FOCUS_RING, colors.primary) else null,
        modifier = modifier,
    ) {
        Row(modifier = Modifier.heightIn(min = Sizes.minTouchTarget).padding(start = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
            Icon(painter = painterResource(R.drawable.ic_search), contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(Sizes.fieldIcon))
            BasicTextField(
                value = query,
                onValueChange = actions::search,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Spacing.m)
                    .focusRequester(focus)
                    .onFocusChanged { focused = it.isFocused }
                    .semantics { contentDescription = description },
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) Text(description, style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant, maxLines = 1)
                        inner()
                    }
                },
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { actions.search("") }) {
                    Icon(painter = painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.sessions_search_clear), tint = colors.onSurfaceVariant)
                }
            }
        }
    }
}

/**
 * Right after a switch (design.md §5 PC chip, "Connecting"): "Connecting to <PC>…" with the 14 dp spinner and a 4 dp
 * indeterminate `tertiary` line (live work, static at 40 % with reduced motion). The old PC's rows are not shown: this
 * ViewModel belongs to the new PC. A polite live region, so TalkBack reads it once.
 */
@Composable
private fun ConnectingBody(pcName: String, live: Boolean) {
    Column {
        if (live) {
            if (reducedMotion()) {
                LinearProgressIndicator(progress = { STATIC_PROGRESS }, modifier = Modifier.fillMaxWidth().height(Sizes.progressLine), color = MaterialTheme.colorScheme.tertiary, trackColor = Color.Transparent)
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(Sizes.progressLine), color = MaterialTheme.colorScheme.tertiary, trackColor = Color.Transparent)
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = Spacing.blockPadding, vertical = Spacing.xxl).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            if (live) RunningSpinner()
            Text(
                text = stringResource(R.string.sessions_connecting, pcName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyBody() {
    Column(modifier = Modifier.padding(horizontal = Spacing.blockPadding, vertical = Spacing.l)) {
        Text(text = stringResource(R.string.sessions_empty_title), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = stringResource(R.string.sessions_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** History pages in as the end of the list comes into view (protocol §4: the same `session.list`, a larger limit). */
@Composable
private fun LoadMoreAtTheEnd(list: LazyListState, ledger: List<LedgerItem>, searching: Boolean, loadMore: () -> Unit) {
    // Not while searching: a few matches must not page the whole history in (the footer button still can). Grouped by
    // project the history comes from the tree, so `session.list` does not page under it.
    val wantsMore = !searching && (ledger.lastOrNull() as? LedgerItem.Footer)?.end == HistoryEnd.More
    LaunchedEffect(list, wantsMore) {
        if (!wantsMore) return@LaunchedEffect
        snapshotFlow { list.layoutInfo.visibleItemsInfo.lastOrNull()?.index == list.layoutInfo.totalItemsCount - 1 }
            .distinctUntilChanged()
            .collect { atEnd -> if (atEnd) loadMore() }
    }
}

/**
 * `labelMedium` `onSurfaceVariant` section header on [gutter] (16 dp on the Stocks lists, the block's 20 dp in History);
 * Pinned carries a 16 dp pin (board `.sec`).
 */
@Composable
internal fun SectionHeader(text: String, pinned: Boolean = false, gutter: Dp = Spacing.listGutter) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = gutter, end = gutter, top = Spacing.l, bottom = Spacing.s)
            .semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        if (pinned) {
            Icon(
                painter = painterResource(R.drawable.ic_push_pin),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(SECTION_ICON),
            )
        }
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun QuietLine(text: String, gutter: Dp = Spacing.listGutter) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = gutter, vertical = Spacing.l),
    )
}

@Composable
private fun sessionsMessage(message: SessionsMessage): String = when (message) {
    is SessionsMessage.RenameFailed -> stringResource(R.string.session_rename_failed, message.reason)
    is SessionsMessage.CreateFailed -> stringResource(R.string.sessions_new_failed, message.reason)
    is SessionsMessage.ProfileFellBack -> stringResource(R.string.sessions_profile_fell_back, message.name)
}

private val SECTION_ICON = 16.dp
private val FOCUS_RING = 2.dp
private const val STATIC_PROGRESS = 0.4f
