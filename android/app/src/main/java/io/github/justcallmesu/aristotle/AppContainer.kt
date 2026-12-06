package io.github.justcallmesu.aristotle

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import io.github.justcallmesu.aristotle.background.BackgroundController
import io.github.justcallmesu.aristotle.background.Notifier
import io.github.justcallmesu.aristotle.data.AlertRouter
import io.github.justcallmesu.aristotle.data.AppLog
import io.github.justcallmesu.aristotle.data.Diagnostics
import io.github.justcallmesu.aristotle.background.DebugShare
import io.github.justcallmesu.aristotle.data.AppLock
import io.github.justcallmesu.aristotle.data.AppSettings
import io.github.justcallmesu.aristotle.data.AuthBroker
import io.github.justcallmesu.aristotle.data.AttachmentFiles
import io.github.justcallmesu.aristotle.data.ApplyingPreferencesStore
import io.github.justcallmesu.aristotle.data.HomeViewStore
import io.github.justcallmesu.aristotle.data.DeviceMaker
import io.github.justcallmesu.aristotle.data.QuoteGate
import io.github.justcallmesu.aristotle.data.QuoteSource
import io.github.justcallmesu.aristotle.data.WhatsNewCard
import io.github.justcallmesu.aristotle.data.ResumedSessions
import io.github.justcallmesu.aristotle.data.ScreenFocus
import io.github.justcallmesu.aristotle.data.SessionWatcher
import io.github.justcallmesu.aristotle.data.AesGcmTokenCipher
import io.github.justcallmesu.aristotle.data.CertificateProbe
import io.github.justcallmesu.aristotle.data.CredentialCodec
import io.github.justcallmesu.aristotle.data.CredentialStore
import io.github.justcallmesu.aristotle.data.ConnectionLog
import io.github.justcallmesu.aristotle.data.ServerEndpoint
import io.github.justcallmesu.aristotle.data.AndroidNetworkWatch
import io.github.justcallmesu.aristotle.data.HttpClients
import io.github.justcallmesu.aristotle.data.PcStatusSource
import io.github.justcallmesu.aristotle.data.HttpLinkDialer
import io.github.justcallmesu.aristotle.data.KeystoreTokenKey
import io.github.justcallmesu.aristotle.data.LinkManager
import io.github.justcallmesu.aristotle.data.AndroidMulticastGuard
import io.github.justcallmesu.aristotle.data.AndroidNsdBrowser
import io.github.justcallmesu.aristotle.data.AndroidWifiWatch
import io.github.justcallmesu.aristotle.data.FindState
import io.github.justcallmesu.aristotle.data.LanAutoFind
import io.github.justcallmesu.aristotle.data.PcFinder
import io.github.justcallmesu.aristotle.data.PcSearch
import io.github.justcallmesu.aristotle.data.TcpPortProbe
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.PcDataMigration
import io.github.justcallmesu.aristotle.data.PcForget
import io.github.justcallmesu.aristotle.data.PcRecords
import io.github.justcallmesu.aristotle.data.ProfileSelection
import io.github.justcallmesu.aristotle.data.SessionPins
import io.github.justcallmesu.aristotle.data.CredentialState
import io.github.justcallmesu.aristotle.data.SharedPreferencesStore
import io.github.justcallmesu.aristotle.data.chat.ChatDrafts
import io.github.justcallmesu.aristotle.background.AppLocales
import io.github.justcallmesu.aristotle.data.AppLanguage
import io.github.justcallmesu.aristotle.data.PcCredentials
import io.github.justcallmesu.aristotle.data.serverEndpointFor
import io.github.justcallmesu.aristotle.data.stocks.AlertPolicy
import io.github.justcallmesu.aristotle.data.stocks.AnalysisLang
import io.github.justcallmesu.aristotle.data.stocks.StockAlert
import io.github.justcallmesu.aristotle.data.stocks.StockAlertStore
import io.github.justcallmesu.aristotle.data.stocks.StockAlertWatcher
import io.github.justcallmesu.aristotle.data.stocks.StockNotices
import io.github.justcallmesu.aristotle.data.stocks.StockOpen
import io.github.justcallmesu.aristotle.data.stocks.StocksApi
import io.github.justcallmesu.aristotle.data.stocks.StocksTransport
import java.util.Locale
import io.github.justcallmesu.aristotle.data.terminal.TerminalAccess
import io.github.justcallmesu.aristotle.data.terminal.TerminalDialer
import io.github.justcallmesu.aristotle.background.AndroidUpdateDevice
import io.github.justcallmesu.aristotle.data.update.AppUpdate
import io.github.justcallmesu.aristotle.data.update.AppUpdates
import io.github.justcallmesu.aristotle.data.update.OwnVersion
import io.github.justcallmesu.aristotle.data.update.UpdateFiles
import io.github.justcallmesu.aristotle.data.update.UpdateNotice
import io.github.justcallmesu.aristotle.data.update.UpdateTarget
import java.io.File
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Why the app went back to the pair screen on its own. */
enum class PairNotice {
    /** The laptop refused the token (revoked). */
    Revoked,

    /** The stored pairing could never be used again (no pin from an old build, lost key) and was removed (D28). */
    PairAgain,
}

/**
 * A notification asked to show [sessionId]'s chat; [showPrompt]: with the prompt sheet up (T12). [profile]: the
 * session's Hermes profile (null = the relay's launch profile, T14).
 */
data class OpenChat(val sessionId: String, val title: String?, val showPrompt: Boolean, val profile: String? = null)

/**
 * The app's long-lived objects, built once per process. No DI framework. [diagnostics]: the debug log and crash report
 * (Q80b, TL2), started by the application before this.
 */
class AppContainer(context: Context, val diagnostics: Diagnostics) {
    private val appContext: Context = context.applicationContext

    /** Process-lifetime work (credential reads and wipes); the store moves it off the main thread. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    // The files the start step ([PcDataMigration]) reads and rewrites before anything else does.
    private val credentialsPrefs = SharedPreferencesStore(context.getSharedPreferences(CREDENTIALS_FILE, Context.MODE_PRIVATE))
    private val historyPrefs = SharedPreferencesStore(context.getSharedPreferences(HISTORY_FILE, Context.MODE_PRIVATE))

    /**
     * The connection history (Q73): its own app-private file, kept from backups like the credentials (allowBackup off,
     * every domain excluded in the backup rules). Written in the background, on its own queue.
     */
    val connectionLog = ConnectionLog(
        historyPrefs,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        // After Unpair nothing is written: a late event of the old pairing must not start a new history.
        paired = { credentials.state.value is CredentialState.Paired },
    )

    val credentials: CredentialStore = CredentialStore(
        credentialsPrefs,
        CredentialCodec(AesGcmTokenCipher(encryptKey = KeystoreTokenKey::getOrCreate, decryptKey = KeystoreTokenKey::existing)),
        events = connectionLog,
    )

    /** The id of the active PC (null: none, or its token cannot be opened right now): the history and Settings follow it. */
    val activePcId: StateFlow<String?> = credentials.state
        .map { (it as? CredentialState.Paired)?.credentials?.pcId }
        .stateIn(scope, SharingStarted.Eagerly, null)
    val httpClients = HttpClients()
    val certificateProbe = CertificateProbe()

    /**
     * The one link to the paired PC (T09), for every screen; it runs off the main thread. The link turns
     * its own errors into an offline round; the handler is the last guard, so nothing it starts can crash
     * the app (only the error's type is logged, never a message that could hold a token).
     */
    private val linkScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, e -> AppLog.w("link: uncaught", e) })
    private val dialer = HttpLinkDialer(httpClients)

    /** The phone's network; the link follows it, and a change ends every open terminal (Q55). */
    val network = AndroidNetworkWatch(context)
    val link = LinkManager(
        scope = linkScope,
        credentials = credentials.state,
        dialer = dialer,
        network = network,
        memory = credentials,
        history = connectionLog,
    )

    /** The phone's Wi-Fi (Q65): its joins start LAN discovery, its /24 is what "Find PC on this Wi-Fi" probes. */
    private val wifi = AndroidWifiWatch(context, log = AppLog::d)

    /** LAN discovery (Q65, TL1): finds the paired PC's new Wi-Fi address; trusted only through the pinned `/healthz`. */
    private val finder = PcFinder(
        browser = AndroidNsdBrowser(context),
        multicast = AndroidMulticastGuard(context),
        health = dialer,
        ports = TcpPortProbe(),
        onFound = link::useFound,
        log = AppLog::d,
        events = connectionLog,
    )

    /** Settings' "Find PC on this Wi-Fi": announcement first, then the /24. Never automatic (Q65). */
    val pcSearch = PcSearch { onPhase ->
        (credentials.state.value as? CredentialState.Paired)?.credentials?.let { pc -> finder.findOnWifi(pc, wifi, onPhase) } ?: FindState.NotFound
    }

    /** T19b: whether the Terminal entry shows (`/v1/me` on every connect), and where a terminal opens. */
    /** `GET /v1/pc-status` over the pinned client (Q78); the Home card's poller reads through it. */
    val pcStatus: PcStatusSource = dialer

    /** `/v1/stocks/…` over the same pinned client (TS2, protocol §20). */
    val stocksTransport: StocksTransport = dialer

    val terminalAccess = TerminalAccess(linkScope, link.state, credentials.state, dialer)

    /** Opens terminal sockets with the link's pinned clients (never the relay socket). */
    val terminalDialer: TerminalDialer = dialer

    val settings = AppSettings(ApplyingPreferencesStore(context.getSharedPreferences(SETTINGS_FILE, Context.MODE_PRIVATE)))

    /**
     * The app lock (Q61, TS2). Built with the process, so a new process starts locked while the lock is on; the
     * activity callbacks below drive it. [auth] asks the activity on screen for a fingerprint or the screen lock.
     */
    val appLock = AppLock(
        enabled = { settings.appLock.value },
        timeout = { settings.lockTimeout.value },
        now = SystemClock::elapsedRealtime,
        schedule = { delayMillis, action -> Handler(Looper.getMainLooper()).postDelayed(action, delayMillis) },
    )
    val auth = AuthBroker(appLock, lockOn = { settings.appLock.value }, turnOff = { settings.setAppLock(false) })

    /** Picked photos and files, prepared in the app cache until sent (T16). */
    val attachments = AttachmentFiles(context)

    /** Unsent composer text per session (T13): this phone only, written in the background as the user types. */
    val drafts = ChatDrafts(ApplyingPreferencesStore(context.getSharedPreferences(DRAFTS_FILE, Context.MODE_PRIVATE)))

    /** The one-time "What's new" card after an update (Q64, TV2). */
    val whatsNew = WhatsNewCard(settings, BuildConfig.VERSION_CODE)

    /** The loading-screen quotes (TQ1): `quotes.json` is an asset copied from docs/ at build time; parsed once, off the main thread. */
    val quotes = QuoteSource({ context.assets.open("quotes.json") }, settings)

    /** When the quote loading screen shows (Q44); the main thread owns it. */
    val quoteGate = QuoteGate()

    /** The Hermes profile the list shows and the watcher follows (Q25, T14), remembered per PC. */
    val profileSelection = ProfileSelection(ApplyingPreferencesStore(context.getSharedPreferences(SETTINGS_FILE, Context.MODE_PRIVATE)))

    /** Session pins on this phone only (T14; Hermes' own pin is not readable over the relay). */
    private val pinsStore = ApplyingPreferencesStore(context.getSharedPreferences(PINS_FILE, Context.MODE_PRIVATE))
    val pins = SessionPins(pinsStore)

    /** Home's history view per profile (Q81d, TY3); beside the pins, so Unpair ends it with them. */
    val homeViews = HomeViewStore(pinsStore)
    val notifier = Notifier(context)

    /**
     * What this phone keeps per PC, ended together by Unpair and a finished re-pair (TS1). Unpair also empties the
     * debug log and any crash report (Q80b, TL2).
     */
    val records = PcRecords(credentials, profileSelection, pins, drafts, clearHistory = { pcId ->
        connectionLog.clear(pcId)
        withContext(Dispatchers.IO) { diagnostics.clear() }
    })
    val background = BackgroundController(context, link, credentials.state, settings, scope)

    /** What a forgotten PC leaves behind on disk: its entry, the history and debug log, the server versions (B1). */
    private val forgetting = PcForget(credentials, clearLogs = { pcId ->
        pcId?.let { connectionLog.clear(it) }
        withContext(Dispatchers.IO) { diagnostics.clear() }
    })

    /** HyperOS stops background apps unless told otherwise; the battery guide is for these phones (spec Q27). */
    val isXiaomiFamily = DeviceMaker.isXiaomiFamily(Build.MANUFACTURER, Build.BRAND)

    /** The session open on screen; the chat screen (T11) sets it. No notification is posted for it. */
    val openSession = MutableStateFlow<String?>(null)

    /** Set by a notification tap, taken (set back to null) by the screen that shows the chat. */
    val openChat = MutableStateFlow<OpenChat?>(null)

    /**
     * TBA2: the stock alerts this phone read from the PC (protocol §20.4): the long-poll cursor per PC (a restart neither
     * floods nor loses alerts), the list Stocks home and the alerts page show. Unpair clears it.
     */
    val stockAlerts = StockAlertStore(ApplyingPreferencesStore(context.getSharedPreferences(STOCK_ALERTS_FILE, Context.MODE_PRIVATE)))

    /** Set by a stock notification's tap ([OpenStock]), taken (set back to null) by the pages once shown. */
    val stockOpen = MutableStateFlow<StockOpen?>(null)

    /**
     * UP2 (Q132, P17-P20): the in-app updater. It asks aristotle-server (Hermes may be down) on every connect and every
     * 6 h; the download goes to the cache's update/ folder only when the user taps Update.
     */
    val appUpdates = AppUpdates(
        scope = linkScope,
        target = combine(credentials.state, link.state, UpdateTarget::of).stateIn(linkScope, SharingStarted.Eagerly, null),
        own = OwnVersion(BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME),
        source = dialer,
        store = ApplyingPreferencesStore(context.getSharedPreferences(SETTINGS_FILE, Context.MODE_PRIVATE)),
        files = UpdateFiles(File(context.cacheDir, UPDATE_DIR)),
        device = AndroidUpdateDevice(context),
        notice = object : UpdateNotice {
            override fun show(update: AppUpdate) = notifier.postUpdate(update.version)
            override fun cancel() = notifier.cancelUpdate()
        },
    )

    /** Set by the update notification's tap, taken (set back to false) by the pages once Settings › About shows. */
    val openUpdate = MutableStateFlow(false)

    /** Sessions the current relay socket has resumed: the watcher and the chat screen share it (one resume each). */
    val resumedSessions = ResumedSessions()
    private val alerts = AlertRouter()

    private val notice = MutableStateFlow<PairNotice?>(null)
    val pairNotice: StateFlow<PairNotice?> = notice.asStateFlow()

    /** Bumped on every forget, so the pair screen starts from a fresh form. */
    private val epoch = MutableStateFlow(0)
    val pairEpoch: StateFlow<Int> = epoch.asStateFlow()

    init {
        // First, before anything reads drafts, history or alerts: those readers start below or are built from this container
        // later (screens), and the link, the finder and the alert watcher only start after this line. Credentials are read
        // as clear-text keys, so no Keystore call and no wait for [reloadCredentials].
        PcDataMigration(credentialsPrefs, ApplyingPreferencesStore(context.getSharedPreferences(SETTINGS_FILE, Context.MODE_PRIVATE)), pinsStore, drafts, connectionLog, stockAlerts).run()
        connectionLog.start()
        reloadCredentials()
        scope.launch(Dispatchers.Default) { quotes.load() }
        link.start()
        LanAutoFind(linkScope, wifi.current, wifi, link.state, { (credentials.state.value as? CredentialState.Paired)?.credentials }, finder).start()
        terminalAccess.start()
        // A revoke names its PC: that PC goes, even when the user switched to another one meanwhile (B1).
        scope.launch { PcForget.revokes(link.state).collect { pcId -> forgetRevoked(pcId) } }
        scope.launch { link.state.map(::linkLogLine).distinctUntilChanged().collect { AppLog.i(it) } }
        scope.launch { credentials.state.collect { profileSelection.follow((it as? CredentialState.Paired)?.credentials?.pcId) } }
        notifier.createChannels()
        watchSessions()
        watchStockAlerts()
        // Off the main thread: it empties the update folder and reads what the last run left.
        linkScope.launch(Dispatchers.IO) { appUpdates.start() }
        // A held install confirmation is shown again whenever the app comes to the front (UP2b).
        scope.launch { background.appVisible.filter { it }.collect { appUpdates.appResumed() } }
    }

    /**
     * The stock alerts long-poll (TBA2, TSC0 §2): process-wide, so the "keep connected" service (which keeps the process)
     * keeps it with the app closed; with that off it runs only while the app is on screen (Q109, [AlertPolicy]). It
     * needs only aristotle-server, not Hermes ([serverEndpointFor]). New alerts become notifications on the stock channel.
     */
    private fun watchStockAlerts() {
        val target = combine(credentials.state, link.state, background.appVisible, background.keepRunning, AlertPolicy::target)
        StockAlertWatcher(
            scope = linkScope,
            target = target,
            pcIdOf = { it.pc.pcId },
            poll = { t, after, wait -> StocksApi { request -> stocksTransport.send(t.pc, t.endpoint, request) }.alerts(after, wait, alertLang()) },
            store = stockAlerts,
            notify = ::postStockAlerts,
        ).start()
    }

    private fun postStockAlerts(alerts: List<StockAlert>) {
        val words = notifier.stockWords()
        val recent = stockAlerts.feed.value.items
        StockNotices.toPost(alerts, recent, words).forEach(notifier::postStock)
    }

    /** The language the alert and brief texts are written in (Q105): the app's, sent with every long-poll. */
    private fun alertLang(): String = when (AppLocales.current(appContext, settings)) {
        AppLanguage.English -> AnalysisLang.EN
        AppLanguage.Indonesian -> AnalysisLang.ID
        AppLanguage.System -> AnalysisLang.of(Locale.getDefault())
    }

    /** Notifications from the watched sessions (T10); router and notifier run on the main thread. */
    private fun watchSessions() {
        scope.launch {
            SessionWatcher(link, resumed = resumedSessions, profile = profileSelection.selected, onUnserved = { profileSelection.fallBack(it) }).alerts().flowOn(Dispatchers.Default).collect { alert ->
                alerts.onAlert(alert, ScreenFocus(background.appVisible.value, openSession.value)).forEach(notifier::apply)
            }
        }
        scope.launch { openSession.filterNotNull().collect { id -> alerts.onOpened(id).forEach(notifier::apply) } }
    }

    /** A "needs you" notification was swiped away (main thread, like the router's other callers). */
    fun onAlertDismissed(sessionId: String, promptId: String) = alerts.onDismissed(sessionId, promptId)

    /** Reads the stored pairing again (at start, and Retry after the Keystore was unavailable). */
    fun reloadCredentials() {
        scope.launch { if (credentials.load()) notice.value = PairNotice.PairAgain }
    }

    /** Forgets the active PC and returns to pairing, optionally telling the user why. */
    fun forgetPc(reason: PairNotice?) = forget(reason, activePcId.value) { forgetting.active() }

    /**
     * [pcId] revoked this phone: that PC's entry goes, never the one active by then (B1). With no other PC stored this
     * is the pair screen with the Revoked notice, as before; with another one the store moves to it (MP4 adds its banner).
     */
    private fun forgetRevoked(pcId: String) = forget(PairNotice.Revoked, pcId) { forgetting.revoked(pcId) }

    /** [pcId]: the PC that goes, null when it is not known (then every PC's alert state goes, as before MP3). */
    private fun forget(reason: PairNotice?, pcId: String?, removeEntry: suspend () -> Unit) {
        notice.value = reason
        epoch.value += 1
        clearAlerts()
        clearStockState(pcId)
        scope.launch {
            // A pairing that ended (Revoked, lost key) leaves no log of it behind, like Unpair ([PcForget]).
            removeEntry()
            clearAlerts()
            clearStockState(pcId)
        }
    }

    /**
     * Settings' Unpair (TS1): the pairing, its addresses, the PC's settings, every draft and its notifications go;
     * back to pairing. The tray is swept again once the pairing is gone, for an alert that raced the wipe (TS1b).
     */
    fun unpair(pcId: String) {
        notice.value = null
        epoch.value += 1
        clearAlerts()
        clearStockState(pcId)
        scope.launch {
            records.unpair(pcId)
            clearAlerts()
            clearStockState(pcId)
        }
    }

    /**
     * Settings' delete on a saved address (Q73): gone from the store first, then the link leaves it if it is on it.
     * False when it was not deleted (the last address, or no longer stored).
     */
    suspend fun deleteAddress(endpoint: ServerEndpoint): Boolean {
        val pc = (credentials.state.value as? CredentialState.Paired)?.credentials ?: return false
        return credentials.forgetAddress(pc.pcId, endpoint).also { deleted -> if (deleted) link.addressRemoved(endpoint) }
    }

    /** The old PC's session notifications leave the tray (main thread, like the router). */
    private fun clearAlerts() {
        alerts.reset().forEach(notifier::apply)
        notifier.cancelAlerts()
    }

    /**
     * The old PC's stock alerts (cursor, list, tray) and a pending notification tap go. Run again once the pairing is
     * gone: a long-poll answer that landed in between would write the old PC's cursor and feed back (TBA2 MINOR-3).
     */
    private fun clearStockState(pcId: String?) {
        if (pcId != null) stockAlerts.clear(pcId) else stockAlerts.clearAll()
        stockOpen.value = null
    }

    fun clearPairNotice() {
        notice.value = null
    }

    /** The debug log's line for a link state: its kind, cause and network only (no address, no server text). */
    private fun linkLogLine(state: LinkState): String = when (state) {
        is LinkState.Online -> "link state=Online network=${state.endpoint.network}"
        is LinkState.Offline -> "link state=Offline cause=${state.cause}"
        else -> "link state=${state.javaClass.simpleName}"
    }

    private companion object {
        const val CREDENTIALS_FILE = "credentials"
        const val SETTINGS_FILE = "settings"
        const val DRAFTS_FILE = "drafts"
        const val PINS_FILE = "pins"
        const val HISTORY_FILE = "connection_history"
        const val STOCK_ALERTS_FILE = "stock_alerts"
        const val UPDATE_DIR = "update"
    }
}

class AristotleApplication : Application() {
    private lateinit var diagnostics: Diagnostics
    val container: AppContainer by lazy { AppContainer(this, diagnostics) }

    override fun onCreate() {
        super.onCreate()
        // First, so the crash handler and the debug log (Q80b, TL2) cover everything after it.
        diagnostics = DebugShare.diagnostics(this).also { it.start() }
        registerActivityLifecycleCallbacks(VisibilityCallbacks())
    }

    /** Tells the background controller (T10) and the app lock (TS2) when the app comes on screen and leaves it. */
    private inner class VisibilityCallbacks : ActivityLifecycleCallbacks {
        override fun onActivityStarted(activity: Activity) {
            container.appLock.onStarted()
            container.background.onActivityStarted()
        }

        override fun onActivityStopped(activity: Activity) {
            container.appLock.onStopped(activity.isChangingConfigurations)
            container.background.onActivityStopped(activity.isChangingConfigurations)
        }
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }
}
