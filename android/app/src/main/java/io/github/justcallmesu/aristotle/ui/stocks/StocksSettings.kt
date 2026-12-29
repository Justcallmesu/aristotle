package io.github.justcallmesu.aristotle.ui.stocks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Switch
import io.github.justcallmesu.aristotle.data.stocks.AutoRuns
import io.github.justcallmesu.aristotle.ui.theme.AristotleTextStyles
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.stocks.FeeInput
import io.github.justcallmesu.aristotle.data.stocks.FieldProblem
import io.github.justcallmesu.aristotle.data.stocks.StockFees
import io.github.justcallmesu.aristotle.data.stocks.StockFormat
import io.github.justcallmesu.aristotle.ui.components.Block
import io.github.justcallmesu.aristotle.ui.components.FieldFrame
import io.github.justcallmesu.aristotle.ui.settings.RowGroup
import io.github.justcallmesu.aristotle.ui.settings.SettingRow
import io.github.justcallmesu.aristotle.ui.theme.ButtonShape
import io.github.justcallmesu.aristotle.ui.theme.Spacing

/**
 * Settings › Stocks: the broker fees P/L counts with (Q88, `/v1/stocks/settings`, kept on the PC), the Screener's own page
 * (TSC3, [onOpenScreener]) and the broker app (Q94: Ajaib; its Open action shows only when Ajaib is installed).
 */
@Composable
fun StocksSettingsSection(viewModel: StocksViewModel, onOpenScreener: (() -> Unit)? = null, alerts: StockAlertsViewModel? = null) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel, state.reachable) { if (state.reachable) viewModel.showFees() }
    val snackbar = remember { SnackbarHostState() }
    StocksMessages(state.message, snackbar, viewModel::messageShown)
    FeesBlock(state.fees, state.reachable, state.feesSaving, state.feesProblem?.let { stocksErrorText(it) }, viewModel::saveFees)
    alerts?.let { AlertsBlock(it, snackbar) }
    onOpenScreener?.let { ScreenerBlock(it) }
    BrokerBlock()
    SnackbarHost(hostState = snackbar)
}

@Composable
internal fun FeesBlock(fees: StockFees?, online: Boolean, saving: Boolean, problem: String?, onSave: (StockFees) -> Unit) {
    var buy by rememberSaveable(fees) { mutableStateOf(fees?.let { FeeInput.text(it.buyPct) }.orEmpty()) }
    var sell by rememberSaveable(fees) { mutableStateOf(fees?.let { FeeInput.text(it.sellPct) }.orEmpty()) }
    val buyParsed = FeeInput.parse(buy)
    val sellParsed = FeeInput.parse(sell)
    val changed = fees != null && (buyParsed.value != fees.buyPct || sellParsed.value != fees.sellPct)
    Block(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(Spacing.blockPadding), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Text(stringResource(R.string.stocks_fees_title), style = AristotleTextStyles.blockTitle)
            Text(
                text = problem ?: stringResource(if (fees == null) R.string.stocks_fees_loading else R.string.stocks_fees_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FeeField(buy, { buy = it }, stringResource(R.string.stocks_fee_buy), buyParsed.problem, enabled = fees != null && online)
            FeeField(sell, { sell = it }, stringResource(R.string.stocks_fee_sell), sellParsed.problem, enabled = fees != null && online)
            Row {
                TextButton(
                    onClick = {
                        buy = FeeInput.text(StockFees.DEFAULT_BUY)
                        sell = FeeInput.text(StockFees.DEFAULT_SELL)
                    },
                    enabled = fees != null && online,
                    shape = ButtonShape,
                ) { Text(stringResource(R.string.stocks_fees_defaults)) }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        val b = buyParsed.value
                        val s = sellParsed.value
                        if (b != null && s != null) onSave(StockFees(b, s))
                    },
                    enabled = online && changed && buyParsed.value != null && sellParsed.value != null && !saving,
                    shape = ButtonShape,
                ) { Text(stringResource(if (saving) R.string.stocks_saving else R.string.stocks_save)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeeField(value: String, onValue: (String) -> Unit, label: String, problem: FieldProblem?, enabled: Boolean) {
    val bad = problem != null && value.isNotEmpty()
    val flagged = bad && enabled
    val help = stringResource(if (bad) R.string.stocks_fee_range else R.string.stocks_fee_support, StockFormat.fee(StockFees.MAX_PCT))
    val colors = TextFieldDefaults.colors()
    val interaction = remember { MutableInteractionSource() }
    var focused by remember { mutableStateOf(false) }
    val textColor = when {
        !enabled -> colors.disabledTextColor
        flagged -> colors.errorTextColor
        focused -> colors.focusedTextColor
        else -> colors.unfocusedTextColor
    }
    BasicTextField(
        value = value,
        onValueChange = { onValue(it.take(MAX_FEE_CHARS)) },
        enabled = enabled,
        singleLine = true,
        textStyle = LocalTextStyle.current.merge(TextStyle(color = textColor)),
        cursorBrush = SolidColor(if (flagged) colors.errorCursorColor else colors.cursorColor),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        interactionSource = interaction,
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .semantics { if (bad) error(help) },
        decorationBox = { field ->
            TextFieldDefaults.DecorationBox(
                value = value,
                innerTextField = field,
                enabled = enabled,
                singleLine = true,
                visualTransformation = VisualTransformation.None,
                interactionSource = interaction,
                isError = flagged,
                label = { Text(label) },
                suffix = { Text("%") },
                supportingText = { Text(help) },
                colors = colors,
                container = { FieldFrame(focused = focused, error = flagged, modifier = Modifier) {} },
            )
        },
    )
}

/**
 * TBA2 "Alerts": the PC's `alerts` job switch (off = no alert and no automatic analysis, §20.2), today's automatic
 * analyses ("2 of 5", Q87), and the Q109 line: with Keep connected off, alerts arrive only while the app is open.
 */
@Composable
private fun AlertsBlock(viewModel: StockAlertsViewModel, snackbar: SnackbarHostState) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.settingsVisible(true)
        onPauseOrDispose { viewModel.settingsVisible(false) }
    }
    val failed = state.saveProblem?.let { stringResource(R.string.stocks_alerts_save_failed, stocksErrorText(it)) }
    LaunchedEffect(state.saveProblem) {
        if (failed != null) {
            snackbar.showSnackbar(failed)
            viewModel.saveProblemShown()
        }
    }
    val runs = state.autoRuns
    val on = state.alertsOn
    RowGroup(
        listOf(
            {
                SettingRow(
                    title = stringResource(R.string.stocks_alerts_switch),
                    body = stringResource(R.string.stocks_alerts_switch_body, runs?.cap ?: AutoRuns.DEFAULT_CAP),
                    modifier = Modifier.toggleable(
                        value = on == true,
                        enabled = on != null && state.reachable && !state.saving,
                        role = Role.Switch,
                        onValueChange = viewModel::setAlertsOn,
                    ),
                    trailing = { Switch(checked = on == true, onCheckedChange = null, enabled = on != null && state.reachable && !state.saving) },
                )
            },
            {
                Column(modifier = Modifier.fillMaxWidth().padding(start = Spacing.m, end = Spacing.m, top = Spacing.xs, bottom = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    val status = when {
                        state.jobsProblem != null && state.jobs == null -> stocksErrorText(state.jobsProblem!!)
                        state.jobs == null && state.reachable -> stringResource(R.string.stocks_loading)
                        state.jobs == null -> stringResource(R.string.stocks_not_loaded)
                        else -> null
                    }
                    status?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    runs?.let {
                        Text(
                            stringResource(R.string.stocks_auto_runs_today, it.used, it.cap),
                            style = AristotleTextStyles.tabular(MaterialTheme.typography.bodyMedium),
                            modifier = Modifier.padding(top = Spacing.s),
                        )
                    }
                    Text(stringResource(R.string.stocks_alerts_q109), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = Spacing.s))
                }
            },
        ),
    )
}

/** "Screener": setups, liquidity floor, scan interval and the stock list, on its own page. */
@Composable
internal fun ScreenerBlock(onOpen: () -> Unit) {
    RowGroup(
        listOf {
            SettingRow(
                title = stringResource(R.string.screener_settings_row),
                body = stringResource(R.string.screener_settings_row_body),
                modifier = Modifier.clickable(role = Role.Button, onClick = onOpen),
                trailing = { Icon(painter = painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            )
        },
    )
}

/** "Broker app · Ajaib": Open when installed; otherwise it says so and offers nothing (Q94). Checked again on resume. */
@Composable
internal fun BrokerBlock() {
    val context = LocalContext.current
    var installed by remember { mutableStateOf(BrokerApp.launchIntent(context) != null) }
    LifecycleResumeEffect(Unit) {
        installed = BrokerApp.launchIntent(context) != null
        onPauseOrDispose { }
    }
    RowGroup(
        listOf {
            SettingRow(
                title = stringResource(R.string.stocks_broker_app, BrokerApp.NAME),
                body = stringResource(if (installed) R.string.stocks_broker_installed else R.string.stocks_broker_missing, BrokerApp.NAME),
                trailing = if (installed) {
                    { TextButton(onClick = { BrokerApp.open(context) }, shape = ButtonShape) { Text(stringResource(R.string.stocks_broker_open)) } }
                } else {
                    null
                },
            )
        },
    )
}

private const val MAX_FEE_CHARS = 8
