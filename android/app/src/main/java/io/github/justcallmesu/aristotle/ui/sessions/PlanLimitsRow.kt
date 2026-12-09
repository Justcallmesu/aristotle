package io.github.justcallmesu.aristotle.ui.sessions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.chat.PlanLimitsLogic
import io.github.justcallmesu.aristotle.data.chat.PlanReset
import io.github.justcallmesu.aristotle.data.chat.PlanUsage
import io.github.justcallmesu.aristotle.data.chat.PlanWindow
import io.github.justcallmesu.aristotle.ui.theme.AristotleTextStyles
import io.github.justcallmesu.aristotle.ui.theme.Sizes
import io.github.justcallmesu.aristotle.ui.theme.Spacing
import java.time.Instant
import java.time.ZoneId

/** The window's shown percent turns the value `error` from 90 % (design.md §5 Home, as the bar did). */
internal fun limitHigh(window: PlanWindow): Boolean = Math.round(window.usedPercent) >= PlanLimitsLogic.RED_AT

/**
 * Home's Claude limits (Q83) inside the PC block: one labelled text row, `Session 34% · Week 61% · Opus 12% · Sonnet 8%`, that
 * wraps by group at large text. A tap opens one line per window with "resets in…". Only with data: the caller shows no loading
 * or empty state.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanLimitsRow(plan: PlanUsage, expanded: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val now = Instant.now()
    val zone = ZoneId.systemDefault()
    val locale = LocalConfiguration.current.locales[0]
    val names = plan.windows.map { shortName(it) }
    val percents = plan.windows.map { stringResource(R.string.plan_percent, Math.round(it.usedPercent).toInt()) }
    val spoken = stringResource(R.string.plan_title) + ": " + names.indices.joinToString(", ") { names[it] + " " + percents[it] }
    val state = stringResource(if (expanded) R.string.plan_row_open else R.string.plan_row_closed)
    val style = AristotleTextStyles.tabular(MaterialTheme.typography.bodySmall)
    Column(modifier.fillMaxWidth().animateContentSize()) {
        Text(
            text = stringResource(R.string.plan_title),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.clearAndSetSemantics { },
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            itemVerticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                .heightIn(min = Sizes.minTouchTarget)
                .clearAndSetSemantics { contentDescription = spoken; stateDescription = state },
        ) {
            plan.windows.forEachIndexed { index, window ->
                Text(
                    text = buildAnnotatedString {
                        append(names[index] + " ")
                        withStyle(SpanStyle(fontWeight = FontWeight.W600, color = if (limitHigh(window)) colors.error else colors.onSurface)) { append(percents[index]) }
                        if (index < plan.windows.lastIndex) append(" ·")
                    },
                    style = style,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs), modifier = Modifier.padding(bottom = Spacing.s)) {
                plan.windows.forEachIndexed { index, window ->
                    val reset = resetText(PlanLimitsLogic.reset(window.resetsAt, now, zone, locale))
                    Text(
                        text = listOfNotNull(names[index] + " " + percents[index], reset).joinToString(" · "),
                        style = style,
                        color = if (limitHigh(window)) colors.error else colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun resetText(reset: PlanReset): String? = when (reset) {
    PlanReset.Unknown -> null
    PlanReset.Passed -> stringResource(R.string.plan_resets_passed)
    is PlanReset.In -> if (reset.hours == 0) stringResource(R.string.plan_resets_in_m, reset.minutes) else stringResource(R.string.plan_resets_in_hm, reset.hours, reset.minutes)
    is PlanReset.At -> stringResource(R.string.plan_resets_at, reset.text)
}

@Composable
private fun shortName(w: PlanWindow): String = when (w.label) {
    "Current session" -> stringResource(R.string.plan_short_session)
    "Current week" -> stringResource(R.string.plan_short_week)
    "Opus week" -> stringResource(R.string.plan_short_opus)
    "Sonnet week" -> stringResource(R.string.plan_short_sonnet)
    else -> w.label
}
