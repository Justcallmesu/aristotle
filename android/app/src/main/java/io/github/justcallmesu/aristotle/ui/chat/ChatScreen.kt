package io.github.justcallmesu.aristotle.ui.chat

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.alpha
import io.github.justcallmesu.aristotle.data.ChatQuoteTiming
import io.github.justcallmesu.aristotle.data.Quote
import io.github.justcallmesu.aristotle.data.QuoteMotion
import io.github.justcallmesu.aristotle.data.QuoteSource
import io.github.justcallmesu.aristotle.ui.components.ErrorAction
import io.github.justcallmesu.aristotle.ui.components.ErrorPage
import io.github.justcallmesu.aristotle.ui.components.reducedMotion
import io.github.justcallmesu.aristotle.ui.quote.InlineQuote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.chat.ApprovalChoice
import io.github.justcallmesu.aristotle.data.chat.ChatItem
import io.github.justcallmesu.aristotle.data.chat.ChatLoadProblem
import io.github.justcallmesu.aristotle.data.chat.ClarifyAnswer
import io.github.justcallmesu.aristotle.data.chat.ChatState
import io.github.justcallmesu.aristotle.data.chat.ModelGroup
import io.github.justcallmesu.aristotle.data.chat.PickKind
import io.github.justcallmesu.aristotle.data.chat.ReasoningLevels
import io.github.justcallmesu.aristotle.data.chat.SlashCommand
import io.github.justcallmesu.aristotle.data.chat.ToolStatus
import io.github.justcallmesu.aristotle.ui.components.SquareIconButton
import io.github.justcallmesu.aristotle.ui.theme.AristotleTextStyles
import io.github.justcallmesu.aristotle.ui.theme.ButtonShape
import io.github.justcallmesu.aristotle.ui.theme.Sizes
import io.github.justcallmesu.aristotle.ui.theme.Spacing
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    fallbackTitle: String?,
    onBack: () -> Unit,
    focusComposer: Boolean = false,
    /** The opened row's profile, shown until the session says its own (TU1 C4). */
    fallbackProfile: String? = null,
    /** The quotes shown while the history loads (Q59); null: only the quiet line. */
    quotes: QuoteSource? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onStart() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onStop() }
    // Leaving the screen without ON_STOP (the app lock covers it): the process poll stops too (TB1).
    DisposableEffect(viewModel) { onDispose { viewModel.onScreenGone() } }
    val actions = remember(viewModel) { ViewModelPromptActions(viewModel) }
    val composer = remember(viewModel) { ViewModelComposerActions(viewModel) }
    val models = remember(viewModel) { ViewModelModelActions(viewModel) }
    val subagents = remember(viewModel) { ViewModelSubagentActions(viewModel) }
    val background = remember(viewModel) { ViewModelBackgroundActions(viewModel) }
    ChatContentView(
        state = state,
        fallbackTitle = fallbackTitle,
        onBack = onBack,
        onRetry = viewModel::retry,
        onOpenSheet = viewModel::openSheet,
        onMessageShown = viewModel::messageShown,
        actions = actions,
        composer = composer,
        echoes = EchoActions(
            onRetry = viewModel::retrySend,
            onDismiss = viewModel::dismissFailed,
            onMessageShown = viewModel::composerMessageShown,
            onDismissCommand = viewModel::dismissCommand,
        ),
        models = models,
        focusComposer = focusComposer,
        subagents = subagents,
        onOpenSubagent = viewModel::openSubagent,
        fallbackProfile = fallbackProfile,
        quotes = quotes,
        background = background,
    )
}

private class ViewModelBackgroundActions(private val vm: ChatViewModel) : BackgroundActions {
    override fun askStop(processId: String) = vm.askStopProcess(processId)
    override fun confirmStop() = vm.confirmStopProcess()
    override fun cancelStop() = vm.cancelStopProcess()
    override fun resultShown() = vm.processResultShown()
}

private class ViewModelSubagentActions(private val vm: ChatViewModel) : SubagentActions {
    override fun close() = vm.closeSubagent()
    override fun stop(id: String) = vm.stopSubagent(id)
    override fun messageShown() = vm.subagentMessageShown()
}

private class ViewModelModelActions(private val vm: ChatViewModel) : ModelActions {
    override fun open() = vm.openModels()
    override fun close() = vm.closeModels()
    override fun retry() = vm.retryModels()
    override fun pickModel(group: ModelGroup, model: String) = vm.pickModel(group, model)
    override fun pickReasoning(effort: String) = vm.pickReasoning(effort)
    override fun confirm() = vm.confirmModel()
    override fun cancelConfirm() = vm.cancelModelConfirm()
    override fun messageShown() = vm.modelMessageShown()
}

private class ViewModelComposerActions(private val vm: ChatViewModel) : ComposerActions {
    override fun edit(text: String) = vm.editDraft(text)
    override fun send() = vm.send()
    override fun queue() = vm.queue()
    override fun steer() = vm.steer()
    override fun stop() = vm.stop()
    override fun cancelQueued(admissionId: String) = vm.cancelQueued(admissionId)
    override fun pickCommand(command: SlashCommand) = vm.pickCommand(command)
    override fun retryCommands() = vm.retryCommands()
    override fun attach(uris: List<String>, kind: PickKind) = vm.attach(uris, kind)
    override fun removeAttachment(id: String) = vm.removeAttachment(id)
    override fun cameraTarget(): String? = vm.cameraTarget()
    override fun cameraUnavailable() = vm.cameraUnavailable()
    override fun cameraCancelled(target: String) = vm.cameraCancelled(target)
}

/** What a sent message's row can do: Retry, remove a failed one, clear the composer's snackbar, remove a command's row. */
class EchoActions(
    val onRetry: (String) -> Unit,
    val onDismiss: (String) -> Unit,
    val onMessageShown: () -> Unit,
    val onDismissCommand: (String) -> Unit = {},
)

private class ViewModelPromptActions(private val vm: ChatViewModel) : PromptActions {
    override fun hide() = vm.hideSheet()
    override fun closeWithdrawn() = vm.closeWithdrawn()
    override fun choose(key: String, choice: ApprovalChoice) = vm.choose(key, choice)
    override fun confirmAlways(key: String) = vm.confirmAlways(key)
    override fun cancelAlways() = vm.cancelAlways()
    override fun answerClarify(key: String, answers: Map<String, ClarifyAnswer>) = vm.answerClarify(key, answers)
    override fun answerSecret(key: String, field: SecretField) = vm.answerSecret(key, field)
    override fun declineSecret(key: String, field: SecretField) = vm.declineSecret(key, field)
}

/**
 * design.md §5 Chat (v3, Q173): the top bar (back, title, the profile · model · effort line that opens the model sheet),
 * the transcript with this phone's own messages until Hermes shows them, and the dock at the bottom ([ChatDock]): the
 * approval block while an approval waits, the status stack, the composer (T13). Clarify, sudo, secret and on-PC prompts
 * keep the prompt sheet (T12). Edge-to-edge: the composer carries the bottom insets (navigation bar, keyboard).
 */
@Composable
fun ChatContentView(
    state: ChatUiState,
    fallbackTitle: String?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenSheet: () -> Unit,
    onMessageShown: () -> Unit,
    actions: PromptActions,
    composer: ComposerActions,
    echoes: EchoActions,
    /** The top bar's model and reasoning switch (T15). */
    models: ModelActions,
    /** A session just created (T14): the composer takes focus once it shows. */
    focusComposer: Boolean = false,
    /** The opened subagent's page (T17); null: no page. */
    subagents: SubagentActions? = null,
    /** A `delegate_task` child row was tapped (T17); null: rows do not open. */
    onOpenSubagent: ((String) -> Unit)? = null,
    /** The opened row's profile, shown in the top bar until the session says its own (TU1 C4). */
    fallbackProfile: String? = null,
    /** The quotes shown while the history loads (Q59); null: only the quiet line. */
    quotes: QuoteSource? = null,
    /** The status stack's process rows and their Stop dialog (TB1); null: no stack. */
    background: BackgroundActions? = null,
) {
    val feed = state.feed
    val chat = feed.chat
    val live = ChatLive.of(feed, state.link)
    val snackbar = remember { SnackbarHostState() }
    val message = state.sheet.message
    val messageText = message?.let { promptMessage(it) }
    LaunchedEffect(message) {
        if (messageText != null) {
            snackbar.showSnackbar(messageText)
            onMessageShown()
        }
    }
    val composerMessage = state.composer.message
    val composerText = composerMessage?.let { composerMessage(it) }
    LaunchedEffect(composerMessage) {
        if (composerText != null) {
            snackbar.showSnackbar(composerText)
            echoes.onMessageShown()
        }
    }
    val modelMessage = state.model.message
    val modelText = modelMessage?.let { modelMessage(it) }
    LaunchedEffect(modelMessage) {
        if (modelText != null) {
            snackbar.showSnackbar(modelText)
            models.messageShown()
        }
    }
    val killResult = state.background.result
    val processResultText = killResult?.let { processResult(it) }
    LaunchedEffect(killResult) {
        if (processResultText != null) {
            snackbar.showSnackbar(processResultText)
            background?.resultShown()
        }
    }
    // T17: an opened child covers the chat, which stays composed underneath (its scroll position survives) but is
    // hidden from accessibility services while covered.
    val child = state.subagent.open?.let { chat.subagents.byId(it) }?.takeIf { subagents != null }
    val hiddenUnderChild = if (child != null) Modifier.clearAndSetSemantics {} else Modifier
    // Q80a: long-press actions. The host is rebuilt only when Steer's availability flips.
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sheetFor by remember { mutableStateOf<MessageTarget?>(null) }
    var selecting by remember { mutableStateOf<MessageTarget?>(null) }
    var draftEdit by remember { mutableStateOf<DraftEdit?>(null) }
    val steerAllowed = MessageActions.steerAllowed(state.composer)
    val copiedText = stringResource(R.string.msg_copied)
    val actionHost = remember(steerAllowed, context, snackbar, scope, copiedText) {
        val copied: () -> Unit = { scope.launch { snackbar.showSnackbar(copiedText) } }
        MessageActionHost(
            steerAllowed = steerAllowed,
            open = { sheetFor = it },
            copied = copied,
            perform = { action, target ->
                when (action) {
                    MessageAction.Copy -> if (!copyToClipboard(context, target.text)) copied()
                    MessageAction.Share -> shareText(context, target.text)
                    MessageAction.SelectText -> selecting = target
                    MessageAction.Quote -> draftEdit = DraftEdit(System.currentTimeMillis(), MessageActions.quote(target.text), reply = true)
                    // Puts the words in the draft and nothing else: Steer stays the user's tap.
                    MessageAction.Steer -> if (steerAllowed) draftEdit = DraftEdit(System.currentTimeMillis(), target.text, reply = false)
                }
            },
        )
    }
    val current = state.sheet.current(chat)
    val withdrawn = state.sheet.withdrawn
    val lead = ChatStatus.lead(linkDown = ChatDock.linkDown(state.link), live = live, waiting = current != null, running = chat.running)
    val subagentRows = BackgroundLogic.subagentRows(chat.subagents.items)
    val sections = BackgroundLogic.stackVisible(subagentRows, state.background.processes)
    val dock = ChatDock.of(current, withdrawn, lead, sections)
    val host = ChatDock.host(subagentPage = child != null)
    // The stack's folds live here, not in the stack: folding a section moves the approval above it (P17).
    var subagentsOpen by rememberSaveable(chat.sessionId) { mutableStateOf(true) }
    var processesOpen by rememberSaveable(chat.sessionId) { mutableStateOf(true) }
    val keyboard = keyboardUp()
    // The status stack is drawn only with its Stop actions.
    val stackActions = background?.takeIf { dock.stack }
    val layout = ChatDock.layout(
        host = host,
        keyboard = keyboard,
        stack = stackActions != null,
        liveLine = dock.liveLine != LiveLine.None,
        subagents = subagentRows.size,
        subagentsOpen = subagentsOpen,
        processes = state.background.processes.size,
        processesOpen = processesOpen,
    )
    var attachMenu by remember { mutableStateOf(false) }
    val sheetShows = ChatDock.sheetShows(current, withdrawn, state.sheet.open)
    val covered = ChatDock.covered(
        modelSheet = state.model.open,
        modelConfirm = state.model.confirm != null,
        messageSheet = sheetFor != null,
        selectText = selecting != null,
        stopDialog = background != null && state.background.confirm != null,
        promptSheet = sheetShows,
        attachMenu = attachMenu,
    )
    // The dock cannot be lowered: the approval is hidden (disarmed) while a window covers it or when it moves, and
    // raised again from a fresh arming time (P12, P17, RD45 BLOCKER-1). Only the existing hide() / openSheet() move it.
    var dockMemory by rememberSaveable(stateSaver = dockMemorySaver) { mutableStateOf(DockMemory()) }
    val waiting = chat.prompts.mapNotNullTo(HashSet()) { prompt -> prompt.key.takeIf { it !in state.sheet.answered } }
    val dockStep = ChatDock.step(dockMemory, current, waiting, state.sheet.open, loaded = feed.loaded, covered = covered, layout = layout)
    LaunchedEffect(dockStep) {
        dockMemory = dockStep.memory
        when (dockStep.move) {
            DockMove.Hide, DockMove.Lower -> actions.hide()
            DockMove.Raise -> onOpenSheet()
            DockMove.None -> Unit
        }
    }
    // One timer for "Answered elsewhere" in the dock, wherever the dock is drawn.
    CloseWithdrawnLater(dock.approval?.takeIf { it == withdrawn }?.key, actions)
    CompositionLocalProvider(LocalMessageActions provides actionHost) {
        Surface(modifier = Modifier.fillMaxSize().then(hiddenUnderChild), color = MaterialTheme.colorScheme.surface) {
            // Top and sides: the top bar and banner stay clear of a landscape cut-out (T11 review NIT).
            Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))) {
                val sides = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                ChatTopBar(chat, fallbackTitle, fallbackProfile, onBack, onOpenModels = models::open, modifier = sides)
                if (ChatLive.reattachFailed(feed)) ReattachBanner(onRetry, sides)
                // Without the composer (still loading, load failed) this area reaches the bottom edge itself.
                val edge = if (feed.loaded) WindowInsetsSides.Horizontal else WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                val insets = WindowInsets.safeDrawing.only(edge).asPaddingValues()
                // The approval and the stack sit in the room left after the top bar and the composer, so they are
                // measured against that (TB1b); the composer is measured first and keeps its field on screen.
                Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        val outbox = state.composer.outbox
                        val runs = state.slash.runs
                        when {
                            feed.loaded && chat.items.isEmpty() && outbox.isEmpty() && runs.isEmpty() && !chat.running && chat.prompts.isEmpty() -> QuietLine(stringResource(R.string.chat_empty))
                            feed.loaded -> Transcript(
                                chat,
                                live = live,
                                composer = state.composer,
                                runs = runs,
                                insets = insets,
                                echoes = echoes,
                                onOpenSubagent = onOpenSubagent,
                            )
                            feed.problem != null -> LoadFailed(feed.problem, chat.profileName ?: fallbackProfile, state.busyRetryIn, insets, onRetry, onBack)
                            else -> QuietLine(stringResource(R.string.chat_loading))
                        }
                        if (quotes != null && feed.problem == null) LoadingQuote(quotes, feed.loaded)
                        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(insets))
                    }
                    if (feed.loaded) {
                        val docked = sides.padding(start = Spacing.blockGutter, end = Spacing.blockGutter, top = Spacing.blockGap)
                        // While a subagent's page covers the chat the approval is drawn over that page instead (below).
                        val approval = dock.approval?.takeIf { host == DockHost.Chat }
                        DockArea(
                            approval = {
                                approval?.let { ApprovalDock(it, state.sheet, actions, answerable = state.answerable(it), modifier = docked) }
                            },
                            stack = {
                                stackActions?.let { backgroundActions ->
                                    StatusStack(
                                        line = dock.liveLine,
                                        step = chat.step,
                                        link = state.link,
                                        children = chat.subagents.items,
                                        background = state.background,
                                        live = live,
                                        keyboard = keyboard,
                                        subagentsOpen = subagentsOpen,
                                        processesOpen = processesOpen,
                                        onToggleSubagents = { subagentsOpen = !subagentsOpen },
                                        onToggleProcesses = { processesOpen = !processesOpen },
                                        onOpenSubagent = onOpenSubagent,
                                        onStop = backgroundActions::askStop,
                                        modifier = docked,
                                    )
                                }
                            },
                        )
                    }
                }
                if (feed.loaded) {
                    Composer(
                        state.composer,
                        running = chat.running,
                        queued = ComposerLogic.queuedRows(feed, state.composer.outbox),
                        actions = composer,
                        slash = state.slash,
                        modifier = Modifier.padding(top = Spacing.blockGap),
                        focusOnStart = focusComposer,
                        onOpenPrompt = onOpenSheet,
                        waitingFor = current,
                        draftEdit = draftEdit,
                        onAttachMenu = { attachMenu = it },
                    )
                }
            }
        }
    }
    sheetFor?.let { target ->
        MessageActionSheet(target, steerAllowed, onDismiss = { sheetFor = null }) { action ->
            sheetFor = null
            actionHost.perform(action, target)
        }
    }
    selecting?.let { SelectTextScreen(it, onClose = { selecting = null }) }
    if (child != null && subagents != null) {
        SubagentPage(child, state.subagent, live, subagents)
        // v2's approval sheet rose over this page; the docked approval must not hide under it.
        if (host == DockHost.OverSubagent) {
            dock.approval?.let { prompt ->
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    ApprovalDock(
                        prompt,
                        state.sheet,
                        actions,
                        answerable = state.answerable(prompt),
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal))
                            .padding(Spacing.blockGutter),
                    )
                }
            }
        }
    }
    // A sheet prompt the user had lowered stays down when the approval raised over it leaves (RD45 MINOR-3).
    if (sheetShows && dockStep.move != DockMove.Lower) {
        val context = listOfNotNull(chat.title ?: fallbackTitle, chat.profileName).joinToString(" · ")
        val prompt = current.takeIf { state.sheet.open }
        PromptSheet(prompt, state.sheet, context, actions, answerable = state.answerable(prompt))
    }
    if (state.model.open) ModelSheet(state.model, chat, models)
    state.model.confirm?.let { ModelConfirmDialog(it, models) }
    if (background != null) state.background.confirm?.let { StopProcessDialog(it, background) }
}

/** [DockMemory] across a rotation: hidFor, raisedFor ("" for none), then the lowered keys. */
internal val dockMemorySaver = listSaver<DockMemory, String>(
    save = { listOf(it.hidFor.orEmpty(), it.raisedFor.orEmpty()) + it.lowered },
    restore = { saved -> DockMemory(hidFor = saved[0].ifEmpty { null }, raisedFor = saved[1].ifEmpty { null }, lowered = saved.drop(2).toSet()) },
)

/** The keyboard is up; read through [derivedStateOf], so the chat recomposes when it opens or closes, not every frame. */
@Composable
private fun keyboardUp(): Boolean {
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val up by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
    return up
}

/**
 * The approval above the status stack, in the room the composer left. The stack is measured first (it caps itself
 * at [BackgroundLogic.MAX_SHARE] of that room, or folds while the keyboard is up), and the approval gets the rest
 * ([ChatDock.approvalRoom]) and scrolls in it, so a tall approval never squeezes the stack to nothing (RD45 MINOR-2).
 */
@Composable
private fun DockArea(approval: @Composable () -> Unit, stack: @Composable () -> Unit) {
    Layout(contents = listOf(approval, stack)) { (approvals, stacks), constraints ->
        val loose = constraints.copy(minHeight = 0)
        val stackPlaced = stacks.map { it.measure(loose) }
        val room = ChatDock.approvalRoom(constraints.maxHeight, stackPlaced.sumOf { it.height })
        val approvalPlaced = approvals.map { it.measure(loose.copy(maxHeight = room)) }
        val placed = approvalPlaced + stackPlaced
        val width = placed.maxOfOrNull { it.width }?.coerceAtLeast(constraints.minWidth) ?: constraints.minWidth
        layout(width, placed.sumOf { it.height }) {
            var y = 0
            placed.forEach { placeable ->
                placeable.place(0, y)
                y += placeable.height
            }
        }
    }
}

/**
 * Q59: after [ChatQuoteTiming.DELAY_MILLIS] of loading a quote covers the transcript area, stays at least
 * [ChatQuoteTiming.MIN_SHOW_MILLIS], then fades out over the transcript. A history that is quicker never sees it.
 */
@Composable
private fun LoadingQuote(quotes: QuoteSource, loaded: Boolean) {
    val reduced = reducedMotion()
    var quote by remember { mutableStateOf<Quote?>(null) }
    var covering by remember { mutableStateOf(false) }
    val alpha = remember { Animatable(1f) }
    val loadedNow by rememberUpdatedState(loaded)
    LaunchedEffect(Unit) {
        delay(ChatQuoteTiming.delayBeforeShow(0))
        if (loadedNow) return@LaunchedEffect
        val picked = withContext(Dispatchers.Default) { quotes.nextInline() } ?: return@LaunchedEffect
        if (loadedNow) return@LaunchedEffect
        quote = picked
        val shownAt = SystemClock.elapsedRealtime()
        covering = true
        snapshotFlow { loadedNow }.first { it }
        delay(ChatQuoteTiming.holdRemaining(SystemClock.elapsedRealtime() - shownAt))
        alpha.animateTo(0f, tween(QuoteMotion.durationMillis(reduced)))
        covering = false
    }
    val shown = quote
    if (covering && shown != null) InlineQuote(shown, reduced, Modifier.alpha(alpha.value))
}

@Composable
private fun modelMessage(message: ModelMessage): String = when (message) {
    is ModelMessage.Deferred -> stringResource(R.string.model_deferred, reasoningLabelOrModel(message.value))
    ModelMessage.Changed -> stringResource(R.string.model_changed)
    is ModelMessage.Refused -> stringResource(R.string.model_refused, message.reason)
    ModelMessage.NoAnswer -> stringResource(R.string.model_no_answer)
    ModelMessage.NotReady -> stringResource(R.string.model_not_ready)
    ModelMessage.NoToken -> stringResource(R.string.model_no_token)
}

/** A deferred pick names a model or a reasoning level; a level reads as its label. */
@Composable
private fun reasoningLabelOrModel(value: String): String =
    if (value == ReasoningLevels.OFF || value in ReasoningLevels.LEVELS) reasoningLabel(value) else value

@Composable
private fun composerMessage(message: ComposerMessage): String = when (message) {
    is ComposerMessage.StopFailed -> stringResource(R.string.composer_stop_failed, message.reason)
    ComposerMessage.StopUnavailable -> stringResource(R.string.composer_stop_unavailable)
    is ComposerMessage.CancelFailed -> stringResource(R.string.composer_cancel_failed, message.reason)
    is ComposerMessage.TooManyAttachments -> pluralStringResource(R.plurals.attach_too_many, message.limit, message.limit)
    ComposerMessage.CameraUnavailable -> stringResource(R.string.attach_camera_unavailable)
}

@Composable
private fun promptMessage(message: PromptMessage): String = when (message) {
    PromptMessage.AnsweredFirst -> stringResource(R.string.prompt_answered_first)
    PromptMessage.NotSent -> stringResource(R.string.prompt_not_sent)
    is PromptMessage.Refused -> stringResource(R.string.prompt_refused, message.reason)
}

/**
 * design.md §5 Chat top bar (v3, Q173): back as a filled square, then the session's title and under it the profile
 * mark, the profile and the model · effort. Title and line are one button that opens the model sheet (the composer's v2
 * chip: same sheet), 48 dp tall at least (RD45 MAJOR-2). The chat's state lives in the status stack's first line, not
 * here. A chat keeps the profile it was opened in (T14). The line is there before the chat loads, so the bar does not
 * move (C4).
 */
@Composable
private fun ChatTopBar(
    chat: ChatState,
    fallbackTitle: String?,
    fallbackProfile: String?,
    onBack: () -> Unit,
    onOpenModels: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = Sizes.topBarHeight).padding(horizontal = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        SquareIconButton(icon = painterResource(R.drawable.ic_arrow_back), label = stringResource(R.string.nav_back), onClick = onBack)
        ModelLine(chat, fallbackProfile, onOpenModels, modifier = Modifier.weight(1f)) {
            Text(
                text = chat.title ?: fallbackTitle ?: stringResource(R.string.session_untitled),
                style = AristotleTextStyles.chatTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // Its own node inside the button, so TalkBack still reads the title and finds it as a heading.
                modifier = Modifier.semantics(mergeDescendants = true) { heading() },
            )
        }
    }
}

/**
 * The title ([content]) over "[P] pm · claude-opus-5-5 · Medium ▾" in one text, so every " · " is the same (TU1 C3);
 * the whole column is the button that opens the model sheet. Without a model name it reads "Model" (TR MINOR-1: the
 * line is the only way to the model sheet). TalkBack reads the button as profile, model and effort (P14); with no
 * profile or no effort it reads the shorter `composer_model_chip` text.
 */
@Composable
private fun ModelLine(chat: ChatState, fallbackProfile: String?, onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val effort = ReasoningLevels.current(chat.reasoningEffort)?.let { reasoningLabel(it) }
    val fallbackModel = stringResource(R.string.composer_model_fallback)
    val modelName = chat.model?.trim().orEmpty().ifEmpty { fallbackModel }
    val model = ComposerLogic.modelLabel(chat.model, effort, fallback = fallbackModel).orEmpty()
    val profile = (chat.profileName ?: fallbackProfile)?.takeIf { it.isNotBlank() }
    val text = remember(profile, model) {
        buildAnnotatedString {
            if (profile != null) {
                // Decorative (the name follows): an invisible stand-in, so TalkBack does not read the letter.
                appendInlineContent(PROFILE_MARK_ID, MARK_STAND_IN)
                append(' ')
                append(profile)
                append(StatusText.SEPARATOR)
            }
            append(model)
        }
    }
    val markSize = MaterialTheme.typography.bodySmall.lineHeight
    val inline = remember(profile, markSize) {
        if (profile == null) {
            emptyMap()
        } else {
            mapOf(
                PROFILE_MARK_ID to InlineTextContent(Placeholder(markSize, markSize, PlaceholderVerticalAlign.TextCenter)) {
                    ProfileMark(profile)
                },
            )
        }
    }
    val description = if (profile != null && effort != null) {
        stringResource(R.string.chat_model_line_description, profile, modelName, effort)
    } else {
        stringResource(R.string.composer_model_chip, model)
    }
    Column(
        modifier = modifier
            .heightIn(min = Sizes.minTouchTarget)
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        verticalArrangement = Arrangement.Center,
    ) {
        content()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = text,
                inlineContent = inline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(
                painter = painterResource(R.drawable.ic_expand_more),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(Sizes.lineIcon),
            )
        }
    }
}

/**
 * design-notes §5.6: the profile's initial on a 16 dp Soft square (`extraSmall`, `secondaryContainer`), Literata 600
 * at `labelSmall` size, so the chat echoes the avatar tapped on Home. Decorative: the name beside it is the text.
 */
@Composable
private fun ProfileMark(name: String) {
    val style = MaterialTheme.typography.labelSmall.copy(
        fontFamily = AristotleTextStyles.wordmark.fontFamily,
        fontWeight = FontWeight.W600,
        lineHeight = MaterialTheme.typography.labelSmall.fontSize,
        letterSpacing = 0.sp,
    )
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.fillMaxSize().clearAndSetSemantics { },
    ) {
        Box(contentAlignment = Alignment.Center) { Text(text = ChatStatus.initial(name), style = style, maxLines = 1) }
    }
}

private const val PROFILE_MARK_ID = "aristotle.profileMark"
private const val MARK_STAND_IN = "\u2060"

/**
 * The message list. It follows new content while the user is at the bottom; scrolling up stops that and
 * shows "Jump to latest". Stable keys: a delta recomposes only the last row.
 */
@Composable
private fun Transcript(
    chat: ChatState,
    live: Boolean,
    composer: ComposerState,
    runs: List<CommandRun>,
    insets: PaddingValues,
    echoes: EchoActions,
    onOpenSubagent: ((String) -> Unit)?,
) {
    val outbox = composer.outbox
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val follow = remember { mutableStateOf(true) }
    val folds = rememberFolds()
    val lastFailed = remember(chat.items) { chat.items.lastOrNull { it is ChatItem.Tool && it.status == ToolStatus.Failed }?.key }
    val rows = remember(chat.items) { ToolFolding.rows(chat.items) }
    val thinking = live && chat.running && chat.thinking && !chat.streaming
    val userScroll = remember(listState) { UserScrollUp(listState, follow) }
    LaunchedEffect(listState) {
        // At the bottom: follow again. Content grew under a follower (a new chunk, a Markdown block that finished
        // parsing, a row that unfolded): keep the end in view.
        snapshotFlow { listState.canScrollForward }.collect { more ->
            if (!more) follow.value = true else if (follow.value) listState.scrollToEnd()
        }
    }
    val tail = remember(outbox) { ComposerLogic.tail(outbox) }
    val anchored = remember(outbox) { ComposerLogic.anchored(outbox) }
    LaunchedEffect(chat.items.size, chat.items.lastOrNull(), thinking, outbox, runs) {
        if (follow.value) listState.scrollToEnd()
    }
    val direction = LocalLayoutDirection.current
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().nestedScroll(userScroll),
            contentPadding = PaddingValues(
                start = Spacing.listGutter + insets.calculateStartPadding(direction),
                end = Spacing.listGutter + insets.calculateEndPadding(direction),
                top = Spacing.s,
                bottom = Spacing.l + insets.calculateBottomPadding(),
            ),
        ) {
            // Q67: each row's top gap is chosen by the row before it, so the list has no fixed spacing.
            val rhythm = Rhythm()
            echoItems(anchored[null].orEmpty(), echoes, rhythm)
            for (row in rows) {
                val gap = rhythm.next(ChatRhythm.kindOf(row))
                val contentType: Any = if (row is TranscriptRow.Single) row.item::class else TranscriptRow.Folded::class
                item(key = row.key, contentType = contentType) {
                    Box(modifier = Modifier.padding(top = gap)) {
                        TranscriptRowView(row, folds, lastFailed, live, attachmentsOf = { ComposerLogic.userAttachments(it, composer) }, onOpenSubagent = onOpenSubagent)
                    }
                }
                val members = if (row is TranscriptRow.Folded) row.items else listOf((row as TranscriptRow.Single).item)
                members.forEach { member -> anchored[member.key]?.let { echoItems(it, echoes, rhythm) } }
            }
            echoItems(tail, echoes, rhythm)
            for (run in runs) {
                val gap = rhythm.next(RowKind.User)
                item(key = "cmd-${run.id}", contentType = "command") { Box(modifier = Modifier.padding(top = gap)) { CommandRunRow(run, echoes.onDismissCommand) } }
            }
            if (thinking) {
                val gap = rhythm.next(RowKind.Work)
                item(key = "thinking") { Box(modifier = Modifier.padding(top = gap)) { ThinkingLine() } }
            }
        }
        if (!follow.value && listState.canScrollForward) {
            FilledTonalButton(
                onClick = {
                    follow.value = true
                    scope.launch { listState.scrollToEnd() }
                },
                shape = ButtonShape,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.l + insets.calculateBottomPadding()),
            ) {
                Icon(painter = painterResource(R.drawable.ic_arrow_downward), contentDescription = null, modifier = Modifier.size(Sizes.chipIcon))
                Spacer(Modifier.size(Spacing.s))
                Text(stringResource(R.string.chat_jump_latest))
            }
        }
    }
}

/** This phone's own messages (T13 optimistic echo); keyed apart from Hermes' rows. They are user bubbles. */
private fun LazyListScope.echoItems(items: List<Outgoing>, echoes: EchoActions, rhythm: Rhythm) {
    for (outgoing in items) {
        val gap = rhythm.next(RowKind.User)
        item(key = "echo-${outgoing.id}", contentType = "echo") {
            Box(modifier = Modifier.padding(top = gap)) { EchoRow(outgoing, echoes.onRetry, echoes.onDismiss) }
        }
    }
}

/** Walks the rows in list order and hands out each one's top gap ([ChatRhythm]). */
internal class Rhythm {
    private var previous: RowKind? = null

    fun next(kind: RowKind): Dp {
        val gap = ChatRhythm.gap(previous, kind)
        previous = kind
        return gap.size
    }
}

/** A drag or fling towards older messages (only the user's, programmatic scrolls do not pass here). */
private class UserScrollUp(private val list: LazyListState, private val follow: MutableState<Boolean>) : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (available.y > 0f && list.canScrollBackward) follow.value = false
        return Offset.Zero
    }
}

/** To the very end of the last item (a long streaming message is taller than the screen). */
private suspend fun LazyListState.scrollToEnd() {
    val last = layoutInfo.totalItemsCount - 1
    if (last < 0) return
    scrollToItem(last)
    scrollBy(END_SCROLL_PX)
}

private const val END_SCROLL_PX = 1_000_000f

@Composable
internal fun rememberFolds(): FoldState {
    val opened = rememberSaveable(saver = foldSaver) { mutableStateMapOf() }
    return remember(opened) {
        object : FoldState {
            override fun isOpen(key: String, default: Boolean): Boolean = opened[key] ?: default
            override fun toggle(key: String, default: Boolean) {
                opened[key] = !(opened[key] ?: default)
            }
        }
    }
}

private val foldSaver = listSaver<SnapshotStateMap<String, Boolean>, String>(
    save = { map -> map.flatMap { (key, open) -> listOf(key, open.toString()) } },
    restore = { flat -> mutableStateMapOf<String, Boolean>().apply { flat.chunked(2).forEach { (key, open) -> put(key, open.toBoolean()) } } },
)

@Composable
private fun QuietLine(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Spacing.listGutter, vertical = Spacing.xxl),
    )
}

/**
 * design.md §5 banner under the top bar: Hermes refused (or did not answer) the resume on this socket, so the
 * transcript below is what was loaded and no longer follows the session. Retry subscribes again.
 */
@Composable
private fun ReattachBanner(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.m, vertical = Spacing.xs),
    ) {
        Column {
            Row(modifier = Modifier.padding(start = Spacing.l, end = Spacing.m, top = Spacing.m)) {
                Icon(
                    painter = painterResource(R.drawable.ic_error),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(Sizes.fieldIcon),
                )
                Column(modifier = Modifier.padding(start = Spacing.m).weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(
                        text = stringResource(R.string.chat_reattach_failed_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                    Text(
                        text = stringResource(R.string.chat_reattach_failed_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(end = Spacing.xs), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onRetry, shape = ButtonShape) { Text(stringResource(R.string.chat_reattach_retry)) }
            }
        }
    }
}

/** design.md §5 error page: the shared [ErrorPage] with the chat's strip (Phone / Hermes / Chat); [insets] keep the pinned action clear of the system bars. */
@Composable
private fun LoadFailed(problem: ChatLoadProblem, profile: String?, retryingIn: Int?, insets: PaddingValues, onRetry: () -> Unit, onBack: () -> Unit) {
    val copy = remember(problem, profile) { LoadFailedCopy.of(problem, profile) }
    ErrorPage(
        path = copy.path,
        title = stringResource(copy.title),
        body = if (copy.profile != null) stringResource(copy.body, copy.profile) else stringResource(copy.body),
        details = problem.details,
        action = copy.action,
        onAction = if (copy.action == ErrorAction.BackToChats) onBack else onRetry,
        modifier = Modifier.padding(insets),
        cue = LoadFailedCopy.cueOf(problem, retryingIn),
    )
}
