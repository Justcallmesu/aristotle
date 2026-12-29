package io.github.justcallmesu.aristotle.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.justcallmesu.aristotle.BuildConfig
import io.github.justcallmesu.aristotle.data.ServerVersions
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.background.AppChannel
import io.github.justcallmesu.aristotle.background.ChannelPage
import io.github.justcallmesu.aristotle.background.ChannelSwitch
import io.github.justcallmesu.aristotle.background.SystemSettings
import io.github.justcallmesu.aristotle.data.AppLanguage
import io.github.justcallmesu.aristotle.data.LinkState
import io.github.justcallmesu.aristotle.data.LockTimeout
import io.github.justcallmesu.aristotle.data.Network
import io.github.justcallmesu.aristotle.data.PcCredentials
import io.github.justcallmesu.aristotle.data.TextSize
import io.github.justcallmesu.aristotle.data.ThemeChoice
import io.github.justcallmesu.aristotle.ui.components.Block
import io.github.justcallmesu.aristotle.ui.components.SubPageTopBar
import io.github.justcallmesu.aristotle.ui.theme.AristotleTextStyles
import io.github.justcallmesu.aristotle.ui.theme.ButtonShape
import io.github.justcallmesu.aristotle.ui.theme.Sizes
import io.github.justcallmesu.aristotle.ui.theme.Spacing

/**
 * What Settings asks of the app around it. Android owns the notification channels and (on 13+) the app language, so
 * those are read and changed through these, not through [SettingsViewModel].
 */
class SettingsActions(
    val onBack: () -> Unit,
    val onBatteryGuide: () -> Unit,
    val onWhatsNew: () -> Unit = {},
    /** Connection & PCs › Connection history (Q73). */
    val onHistory: () -> Unit = {},
    /** About › Open-source licences (D45). */
    val onLicences: () -> Unit = {},
    val canPostNotifications: () -> Boolean,
    val channelOn: (AppChannel) -> Boolean,
    val currentLanguage: () -> AppLanguage,
    val pickLanguage: (AppLanguage) -> Unit,
    /** The phone has a PIN, pattern or password (the app lock needs one, Q61). */
    val screenLockSet: () -> Boolean = { false },
    /** About › Send debug log (Q80b): opens the share sheet with the log file. */
    val onSendDebugLog: () -> Unit = {},
)

/**
 * The settings screen (Q60, TS1), grouped like Android's own: connection, notifications, appearance, language, security,
 * about. Each category is its own page; its top bar names it, so the page repeats no header (TS3).
 */
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    pc: PcCredentials,
    actions: SettingsActions,
    page: SettingsPage? = null,
    onOpen: (SettingsPage) -> Unit = {},
    /** Settings › Stocks (TS2): its own ViewModel lives with the stocks pages, so the route supplies the section. */
    stocksSection: @Composable () -> Unit = {},
    /** Settings › About's update row (UP2, Q132): the updater is process-wide, so the route supplies it. */
    updateRow: (@Composable () -> Unit)? = null,
    /** Connection & PCs: the stored PCs and what the list does with them (MP6); null shows no list. */
    pcs: SettingsPcs? = null,
) {
    val sheet by viewModel.sheet.collectAsStateWithLifecycle()
    val theme by viewModel.theme.collectAsStateWithLifecycle()
    val textSize by viewModel.textSize.collectAsStateWithLifecycle()
    val lockTimeout by viewModel.lockTimeout.collectAsStateWithLifecycle()
    val appLock by viewModel.appLock.collectAsStateWithLifecycle()
    val link by viewModel.link.collectAsStateWithLifecycle()
    var notificationsOn by remember { mutableStateOf(actions.canPostNotifications()) }
    var channels by remember { mutableStateOf(AppChannel.entries.associateWith(actions.channelOn)) }
    var language by remember { mutableStateOf(actions.currentLanguage()) }
    // Back from a system page (notifications, the app's language): read Android's values again.
    LifecycleResumeEffect(Unit) {
        notificationsOn = actions.canPostNotifications()
        channels = AppChannel.entries.associateWith(actions.channelOn)
        language = actions.currentLanguage()
        onPauseOrDispose { }
    }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            // The list shows its own hero title, so its bar is the back button alone.
            SubPageTopBar(if (page == null) "" else stringResource(page.title), actions.onBack)
            // Stocks settings keep their own gutter and gaps until W2c2 moves them onto blocks.
            val blocks = page != SettingsPage.Stocks
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = if (blocks) Spacing.blockGutter else Spacing.listGutter),
                verticalArrangement = Arrangement.spacedBy(if (blocks) Spacing.blockGap else Spacing.l),
            ) {
                when (page) {
                    null -> SettingsList(
                        link = link,
                        notifications = SettingsSummaries.notifications(notificationsOn, channels),
                        theme = theme,
                        textSize = textSize,
                        language = language,
                        appLock = appLock,
                        lockTimeout = lockTimeout,
                        onOpen = onOpen,
                    )
                    SettingsPage.Connection -> ConnectionSection(viewModel, pc, pcs, actions.onHistory)
                    SettingsPage.Notifications -> NotificationsSection(notificationsOn, channels, actions.onBatteryGuide)
                    SettingsPage.Appearance -> AppearanceSection(theme, textSize, onOpen = viewModel::show)
                    SettingsPage.Language -> LanguageSection(language) { viewModel.show(SettingsSheet.Language) }
                    SettingsPage.Security -> SecuritySection(viewModel, actions.screenLockSet)
                    SettingsPage.About -> AboutSection(pc.pcId, actions.onWhatsNew, actions.onLicences, actions.onSendDebugLog, updateRow)
                    SettingsPage.Stocks -> stocksSection()
                }
                Spacer(Modifier.height(Spacing.xxl))
            }
        }
    }
    when (sheet) {
        SettingsSheet.Theme -> ChoiceSheet(
            title = stringResource(R.string.settings_theme),
            body = null,
            options = ThemeChoice.entries,
            selected = theme,
            label = { themeLabel(it) },
            onPick = viewModel::pickTheme,
            onDismiss = viewModel::close,
        )
        SettingsSheet.TextSize -> ChoiceSheet(
            title = stringResource(R.string.settings_text_size),
            body = stringResource(R.string.settings_text_size_body),
            options = TextSize.entries,
            selected = textSize,
            label = { textSizeLabel(it) },
            onPick = viewModel::pickTextSize,
            onDismiss = viewModel::close,
        )
        SettingsSheet.Language -> ChoiceSheet(
            title = stringResource(R.string.settings_language),
            body = stringResource(R.string.settings_language_body),
            options = AppLanguage.entries,
            selected = language,
            label = { languageLabel(it) },
            onPick = { choice ->
                viewModel.close()
                language = choice
                actions.pickLanguage(choice)
            },
            onDismiss = viewModel::close,
        )
        SettingsSheet.LockTimeout -> ChoiceSheet(
            title = stringResource(R.string.settings_lock_after),
            body = stringResource(R.string.settings_lock_after_body),
            options = LockTimeout.entries,
            selected = lockTimeout,
            label = { lockTimeoutLabel(it) },
            onPick = viewModel::pickLockTimeout,
            onDismiss = viewModel::close,
        )
        null -> Unit
    }
}

/** The category list as the board's four blocks, a one-line summary each (Q72); no section headers. */
@Composable
internal fun SettingsList(
    link: LinkState,
    notifications: NotificationsSummary,
    theme: ThemeChoice,
    textSize: TextSize,
    language: AppLanguage,
    appLock: Boolean,
    lockTimeout: LockTimeout,
    onOpen: (SettingsPage) -> Unit,
) {
    Text(
        text = stringResource(R.string.settings_title),
        style = MaterialTheme.typography.displaySmall,
        modifier = Modifier.padding(start = Spacing.m, end = Spacing.m, bottom = Spacing.s).semantics { heading() },
    )
    settingsBlocks.forEach { block ->
        RowGroup(block.map { page -> { CategoryRow(page, categorySummary(page, link, notifications, theme, textSize, language, appLock, lockTimeout)) { onOpen(page) } } })
    }
}

@Composable
private fun categorySummary(
    page: SettingsPage,
    link: LinkState,
    notifications: NotificationsSummary,
    theme: ThemeChoice,
    textSize: TextSize,
    language: AppLanguage,
    appLock: Boolean,
    lockTimeout: LockTimeout,
): String {
    val two = R.string.settings_summary_two
    return when (page) {
        SettingsPage.Connection -> {
            val word = stringResource(
                when (SettingsSummaries.linkWord(link)) {
                    LinkWord.Connected -> R.string.settings_summary_connected
                    LinkWord.Connecting -> R.string.settings_summary_connecting
                    LinkWord.Offline -> R.string.settings_summary_offline
                    LinkWord.HermesDown -> R.string.settings_summary_hermes_down
                    LinkWord.HermesUpdated -> R.string.settings_summary_hermes_updated
                    LinkWord.Stopped -> R.string.settings_summary_stopped
                    LinkWord.Revoked -> R.string.settings_summary_revoked
                },
            )
            when (SettingsSummaries.linkNetwork(link)) {
                null -> word
                Network.Lan -> stringResource(two, word, stringResource(R.string.settings_summary_wifi))
                Network.Tailscale -> stringResource(two, word, stringResource(R.string.settings_address_tailscale))
            }
        }
        SettingsPage.Notifications -> stringResource(
            when (notifications) {
                NotificationsSummary.On -> R.string.settings_summary_notifications_on
                NotificationsSummary.Off -> R.string.settings_summary_notifications_off
                NotificationsSummary.SomeOff -> R.string.settings_summary_notifications_some_off
            },
        )
        SettingsPage.Appearance -> stringResource(two, themeLabel(theme), textSizeLabel(textSize))
        SettingsPage.Language -> languageLabel(language)
        SettingsPage.Security ->
            if (appLock) stringResource(R.string.settings_summary_lock_on, lockTimeoutLabel(lockTimeout))
            else stringResource(R.string.settings_summary_lock_off)
        SettingsPage.About -> stringResource(R.string.settings_summary_about, BuildConfig.VERSION_NAME)
        SettingsPage.Stocks -> stringResource(R.string.settings_summary_stocks_screener)
    }
}

/** Android owns each channel: the row mirrors its switch and opens its system page (or the app's, while all are off). */
@Composable
private fun NotificationsSection(appAllowed: Boolean, channels: Map<AppChannel, Boolean>, onBatteryGuide: () -> Unit) {
    val context = LocalContext.current
    if (!appAllowed) {
        RowGroup(
            listOf {
                SettingRow(
                    title = stringResource(R.string.settings_notifications_off),
                    body = stringResource(R.string.settings_notifications_off_body),
                    trailing = {
                        TextButton(onClick = { SystemSettings.openNotificationSettings(context) }, shape = ButtonShape) {
                            Text(stringResource(R.string.guide_open_settings))
                        }
                    },
                )
            },
        )
    }
    val openLabel = stringResource(R.string.settings_channel_open)
    RowGroup(AppChannel.entries.map { channel ->
        {
        SettingRow(
            title = stringResource(channel.title),
            body = stringResource(channel.description),
            modifier = Modifier.clickable(onClickLabel = openLabel) {
                when (ChannelSwitch.pageFor(appAllowed)) {
                    ChannelPage.Channel -> SystemSettings.openChannelSettings(context, channel.id)
                    ChannelPage.App -> SystemSettings.openNotificationSettings(context)
                }
            },
            trailing = { Switch(checked = channels[channel] == true, onCheckedChange = null) },
        )
        }
    })
    RowGroup(
        listOf {
            SettingRow(
                title = stringResource(R.string.settings_battery_guide),
                body = stringResource(R.string.settings_battery_guide_body),
                modifier = Modifier.clickable(onClick = onBatteryGuide),
            )
        },
    )
}

@Composable
internal fun AppearanceSection(theme: ThemeChoice, textSize: TextSize, onOpen: (SettingsSheet) -> Unit) {
    RowGroup(
        listOf(
            {
                SettingRow(
                    title = stringResource(R.string.settings_theme),
                    body = themeLabel(theme),
                    modifier = Modifier.clickable { onOpen(SettingsSheet.Theme) },
                )
            },
            {
                SettingRow(
                    title = stringResource(R.string.settings_text_size),
                    body = textSizeLabel(textSize),
                    modifier = Modifier.clickable { onOpen(SettingsSheet.TextSize) },
                )
            },
        ),
    )
}

@Composable
private fun LanguageSection(language: AppLanguage, onOpen: () -> Unit) {
    RowGroup(listOf { SettingRow(title = stringResource(R.string.settings_language), body = languageLabel(language), modifier = Modifier.clickable(onClick = onOpen)) })
}

/**
 * App lock (Q61) and the phone's Terminal switch (Q62). The lock switch moves only after a fingerprint / screen-lock
 * check ([SettingsViewModel.setAppLock]); without a screen lock on the phone it says so and stays off.
 */
@Composable
private fun SecuritySection(viewModel: SettingsViewModel, screenLockSet: () -> Boolean) {
    val appLock by viewModel.appLock.collectAsStateWithLifecycle()
    val lockTimeout by viewModel.lockTimeout.collectAsStateWithLifecycle()
    val showTerminal by viewModel.showTerminal.collectAsStateWithLifecycle()
    val notice by viewModel.lockNotice.collectAsStateWithLifecycle()
    val rows = buildList<@Composable () -> Unit> {
        add {
            SwitchRow(
                title = stringResource(R.string.settings_app_lock),
                body = stringResource(
                    when {
                        notice == LockNotice.NoScreenLock && !appLock -> R.string.settings_app_lock_no_screen_lock
                        appLock -> R.string.settings_app_lock_on_body
                        else -> R.string.settings_app_lock_off_body
                    },
                ),
                checked = appLock,
                onChange = { on -> viewModel.setAppLock(on, screenLockSet()) },
            )
        }
        if (appLock) {
            add {
                SettingRow(
                    title = stringResource(R.string.settings_lock_after),
                    body = lockTimeoutLabel(lockTimeout),
                    modifier = Modifier.clickable { viewModel.show(SettingsSheet.LockTimeout) },
                )
            }
        }
        add {
            SwitchRow(
                title = stringResource(R.string.settings_show_terminal),
                body = stringResource(R.string.settings_show_terminal_body),
                checked = showTerminal,
                onChange = viewModel::setShowTerminal,
            )
        }
    }
    RowGroup(rows)
}

@Composable
private fun lockTimeoutLabel(choice: LockTimeout): String = stringResource(
    when (choice) {
        LockTimeout.Immediately -> R.string.settings_lock_immediately
        LockTimeout.OneMinute -> R.string.settings_lock_1_min
        LockTimeout.FiveMinutes -> R.string.settings_lock_5_min
        LockTimeout.FifteenMinutes -> R.string.settings_lock_15_min
    },
)

/**
 * "Open-source licences" opens the third-party notices (D45). "Send debug log" (Q80b) says what the log holds and
 * what it never holds; it only opens the share sheet. [updateRow]: the in-app updater (UP2), under the version.
 */
@Composable
private fun AboutSection(
    pcId: String,
    onWhatsNew: () -> Unit,
    onLicences: () -> Unit,
    onSendDebugLog: () -> Unit,
    updateRow: (@Composable () -> Unit)? = null,
) {
    val servers by ServerVersions.all.collectAsStateWithLifecycle()
    val server = servers[pcId]
    RowGroup(
        listOfNotNull(
            { SettingRow(title = stringResource(R.string.app_name), body = stringResource(R.string.settings_about_tagline)) },
            {
                SettingRow(
                    title = stringResource(R.string.settings_version),
                    body = stringResource(R.string.settings_app_version_value, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                )
            },
            updateRow,
            {
                SettingRow(
                    title = stringResource(R.string.settings_server_version),
                    body = server?.let { info ->
                        val unknown = stringResource(R.string.settings_server_unknown)
                        stringResource(R.string.settings_server_version_value, info.version ?: unknown, info.protocol)
                    } ?: stringResource(R.string.settings_server_unknown),
                )
            },
            { SettingRow(title = stringResource(R.string.settings_whats_new), body = stringResource(R.string.settings_whats_new_body), modifier = Modifier.clickable(onClick = onWhatsNew)) },
            { SettingRow(title = stringResource(R.string.settings_debug_log), body = stringResource(R.string.settings_debug_log_body), modifier = Modifier.clickable(onClick = onSendDebugLog)) },
            { SettingRow(title = stringResource(R.string.settings_licences), body = stringResource(R.string.settings_licences_body), modifier = Modifier.clickable(onClick = onLicences)) },
            { SettingRow(title = stringResource(R.string.settings_source), body = stringResource(R.string.settings_source_body)) },
        ),
    )
}

/**
 * One block of settings rows: a [Block] with [Spacing.blockGutter] inside, so row text sits [Spacing.blockPadding] from
 * its edge. [title] is the block's own heading, in the block-title font.
 */
@Composable
internal fun RowGroup(rows: List<@Composable () -> Unit>, title: String? = null) {
    if (rows.isEmpty()) return
    Block(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Spacing.s)) {
            if (title != null) {
                Text(
                    text = title,
                    style = AristotleTextStyles.blockTitle,
                    modifier = Modifier.padding(start = Spacing.m, end = Spacing.m, top = Spacing.xs, bottom = Spacing.xs).semantics { heading() },
                )
            }
            rows.forEach { it() }
        }
    }
}

/**
 * The frame of one row in a [RowGroup]: [Sizes.listRowHeight] for one line, [Sizes.twoLineRowHeight] for two (P22),
 * transparent on the block, clipped so a press stays inside it. [modifier] carries the click or toggle.
 */
@Composable
internal fun SettingRowLayout(
    modifier: Modifier = Modifier,
    twoLine: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    text: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .semantics(mergeDescendants = true) {}
            .then(modifier)
            .heightIn(min = if (twoLine) Sizes.twoLineRowHeight else Sizes.listRowHeight)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        leading?.invoke()
        Column(modifier = Modifier.weight(1f), content = text)
        trailing?.invoke()
    }
}

/** One settings row, transparent: it sits in a [RowGroup]. [quiet]: a placeholder with nothing to do yet, its title dimmed. */
@Composable
internal fun SettingRow(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    quiet: Boolean = false,
    titleColor: Color? = null,
    titleStyle: TextStyle? = null,
    bodyStyle: TextStyle? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    SettingRowLayout(modifier = modifier, twoLine = body.isNotEmpty(), trailing = trailing) {
        Text(
            title,
            style = titleStyle ?: MaterialTheme.typography.bodyLarge,
            color = titleColor ?: if (quiet) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        )
        if (body.isNotEmpty()) Text(body, style = bodyStyle ?: MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A switch row for one of the app's own settings (not Android's). */
@Composable
internal fun SwitchRow(title: String, body: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    SettingRow(
        title = title,
        body = body,
        modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        trailing = { Switch(checked = checked, onCheckedChange = null) },
    )
}

@Composable
private fun themeLabel(choice: ThemeChoice): String = stringResource(
    when (choice) {
        ThemeChoice.System -> R.string.settings_theme_system
        ThemeChoice.Light -> R.string.settings_theme_light
        ThemeChoice.Dark -> R.string.settings_theme_dark
    },
)

@Composable
private fun textSizeLabel(choice: TextSize): String = stringResource(
    when (choice) {
        TextSize.Small -> R.string.settings_text_small
        TextSize.Default -> R.string.settings_text_default
        TextSize.Large -> R.string.settings_text_large
    },
)

/** English and Bahasa Indonesia in their own words, so each can be found whatever the app shows now. */
@Composable
private fun languageLabel(choice: AppLanguage): String = stringResource(
    when (choice) {
        AppLanguage.System -> R.string.settings_language_system
        AppLanguage.English -> R.string.settings_language_english
        AppLanguage.Indonesian -> R.string.settings_language_indonesian
    },
)
