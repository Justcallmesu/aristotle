package io.github.justcallmesu.aristotle.ui.sessions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.PcMemory
import io.github.justcallmesu.aristotle.data.PcStatus
import io.github.justcallmesu.aristotle.data.PcStatusFormat
import io.github.justcallmesu.aristotle.data.Uptime
import io.github.justcallmesu.aristotle.ui.components.LinkPathRules
import io.github.justcallmesu.aristotle.ui.theme.AristotleSurfaces
import io.github.justcallmesu.aristotle.ui.theme.AristotleTextStyles
import io.github.justcallmesu.aristotle.ui.theme.AtkinsonMonoFamily
import io.github.justcallmesu.aristotle.ui.theme.Sizes
import io.github.justcallmesu.aristotle.ui.theme.Spacing
import java.util.Locale

/**
 * The PC block's meters (design.md §5 Home): battery, CPU and RAM as label + value (`meterValue`) over a 4 dp bar whose track
 * is `onBlock`. [asOf] is set when the values are old: they are muted and a line says "As of HH:MM". One sentence for TalkBack.
 * Above an effective text scale of 1.15 the meters stack, one per line, instead of sharing one row. A null reading hides its meter.
 */
@Composable
internal fun PcMeters(status: PcStatus, locale: Locale, asOf: String?, modifier: Modifier = Modifier) {
    val sentence = meterSentence(status, locale, asOf)
    val stale = asOf != null
    Column(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = sentence }, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        if (asOf != null) AsOfLine(asOf)
        if (status.hermesRunning == false && !stale) HermesDownLine()
        MeterRow(status, locale, stale)
    }
}

@Composable
private fun MeterRow(status: PcStatus, locale: Locale, stale: Boolean) {
    val colors = MaterialTheme.colorScheme
    val battery = PcStatusFormat.batteryFraction(status.battery)
    val cpu = PcStatusFormat.cpuFraction(status.cpuPercent)
    val ram = PcStatusFormat.ramFraction(status.memory)
    if (battery == null && cpu == null && ram == null) {
        // Nothing to meter: the uptime as text keeps the row from being empty.
        status.uptimeSeconds?.let {
            Text(
                uptimeText(PcStatusFormat.uptime(it)),
                style = AristotleTextStyles.meterValue,
                color = if (stale) colors.onSurfaceVariant else colors.onSurface,
            )
        }
        return
    }
    val appScale = MaterialTheme.typography.labelMedium.fontSize.value / LinkPathRules.BASE_LABEL_SP
    val stacked = LinkPathRules.stacked(LinkPathRules.effectiveScale(LocalDensity.current.fontScale, appScale))
    val meters = buildList<MeterSlot> {
        if (battery != null && status.battery != null) {
            add(MeterSlot(1f) { Meter(stringResource(R.string.pc_battery_label), AnnotatedString(stringResource(R.string.pc_battery_value, status.battery.percent)), battery, stale, status.battery.charging, it) })
        }
        if (cpu != null && status.cpuPercent != null) {
            add(MeterSlot(1f) { Meter(stringResource(R.string.pc_cpu_label), AnnotatedString(stringResource(R.string.pc_cpu_meter_value, PcStatusFormat.percent(status.cpuPercent))), cpu, stale || status.cpuStale, false, it) })
        }
        if (ram != null && status.memory != null) {
            add(MeterSlot(RAM_METER_WEIGHT) { Meter(stringResource(R.string.pc_ram_label), ramValue(status.memory, locale), ram, stale, false, it) })
        }
    }
    if (stacked) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) { meters.forEach { it.content(Modifier.fillMaxWidth()) } }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l)) { meters.forEach { it.content(Modifier.weight(it.weight)) } }
    }
}

private class MeterSlot(val weight: Float, val content: @Composable (Modifier) -> Unit)

/** The RAM value ("7.0 / 11.5 GB") is the longest, so its meter gets more of the shared row. */
internal const val RAM_METER_WEIGHT = 1.55f

@Composable
private fun ramValue(memory: PcMemory, locale: Locale): AnnotatedString {
    val gb = stringResource(R.string.pc_ram_gb, PcStatusFormat.memoryGb(memory.usedBytes, locale), PcStatusFormat.memoryGb(memory.totalBytes, locale))
    val unit = MaterialTheme.typography.bodySmall.toSpanStyle().copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    return buildAnnotatedString {
        append(gb)
        withStyle(unit) { append(" GB") }
    }
}

@Composable
private fun AsOfLine(asOf: String) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Icon(painterResource(R.drawable.ic_history), null, tint = colors.onSurfaceVariant, modifier = Modifier.size(Sizes.lineIcon))
        Text(
            stringResource(R.string.pc_as_of_title, asOf),
            style = AristotleTextStyles.tabular(MaterialTheme.typography.labelMedium),
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun HermesDownLine() {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(painterResource(R.drawable.ic_error), null, tint = colors.error, modifier = Modifier.size(Sizes.chipIcon))
        Text(stringResource(R.string.pc_hermes_down_line), style = MaterialTheme.typography.titleSmall, color = colors.error)
    }
}

@Composable
private fun Meter(label: String, value: AnnotatedString, fraction: Float, stale: Boolean, charging: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, maxLines = 1)
            if (charging) Icon(painterResource(R.drawable.ic_bolt), null, tint = colors.onSurfaceVariant, modifier = Modifier.size(Sizes.lineIcon))
        }
        Text(
            value,
            style = AristotleTextStyles.meterValue,
            color = if (stale) colors.onSurfaceVariant else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier.padding(top = 6.dp).fillMaxWidth().height(Sizes.progressLine),
            color = if (stale) colors.outline else colors.primary,
            trackColor = AristotleSurfaces.onBlock,
            strokeCap = StrokeCap.Round,
            gapSize = Spacing.xs,
            drawStopIndicator = {},
        )
    }
}

private class PcLine(val label: String, val value: String, val error: Boolean = false, val mono: Boolean = false)

/** The lines under the meters while the block's chevron is open: disk, uptime, Hermes, Tailscale and the address. */
@Composable
internal fun PcDetailLines(status: PcStatus, address: String, locale: Locale, stale: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val lines = buildList {
        status.disk?.let {
            add(PcLine(stringResource(R.string.pc_disk_label), stringResource(R.string.pc_disk_value, PcStatusFormat.diskSize(it.freeBytes, locale), PcStatusFormat.diskSize(it.totalBytes, locale))))
        }
        status.uptimeSeconds?.let { add(PcLine(stringResource(R.string.pc_uptime_label), uptimeValue(PcStatusFormat.uptime(it)))) }
        status.hermesRunning?.let {
            add(PcLine(stringResource(R.string.pc_hermes_label), stringResource(if (it) R.string.pc_hermes_running else R.string.pc_hermes_not_running), error = !it))
        }
        status.tailscaleUp?.let { add(PcLine(stringResource(R.string.pc_tailscale_label), stringResource(if (it) R.string.pc_tailscale_up else R.string.pc_tailscale_down))) }
        if (address.isNotBlank()) add(PcLine(stringResource(R.string.pc_address_label), address, mono = true))
    }
    if (lines.isEmpty()) return
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        lines.forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text(line.label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(
                    line.value,
                    style = if (line.mono) {
                        MaterialTheme.typography.bodyMedium.copy(fontFamily = AtkinsonMonoFamily, fontWeight = FontWeight.W500)
                    } else {
                        AristotleTextStyles.tabular(MaterialTheme.typography.bodyMedium)
                    },
                    color = when {
                        line.error -> colors.error
                        stale -> colors.onSurfaceVariant
                        else -> colors.onSurface
                    },
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1.4f),
                )
            }
        }
    }
}

@Composable
private fun uptimeValue(uptime: Uptime): String = when (uptime.kind) {
    Uptime.Kind.DaysHours -> stringResource(R.string.pc_uptime_value_dh, uptime.days, uptime.hours)
    Uptime.Kind.HoursMinutes -> stringResource(R.string.pc_uptime_value_hm, uptime.hours, uptime.minutes)
    Uptime.Kind.Minutes -> stringResource(R.string.pc_uptime_value_m, uptime.minutes)
}

@Composable
private fun uptimeText(uptime: Uptime): String = when (uptime.kind) {
    Uptime.Kind.DaysHours -> stringResource(R.string.pc_uptime_dh, uptime.days, uptime.hours)
    Uptime.Kind.HoursMinutes -> stringResource(R.string.pc_uptime_hm, uptime.hours, uptime.minutes)
    Uptime.Kind.Minutes -> stringResource(R.string.pc_uptime_m, uptime.minutes)
}

/** One sentence for TalkBack: "PC status. Battery 58 percent, processor 27 percent, memory 7.0 of 11.5 gigabytes used. Hermes not running. Values as of 17:40." */
@Composable
private fun meterSentence(status: PcStatus, locale: Locale, asOf: String?): String {
    val readings = listOfNotNull(
        status.battery?.let { stringResource(if (it.charging) R.string.pc_say_charging else R.string.pc_say_battery, it.percent) },
        status.cpuPercent?.let { stringResource(R.string.pc_say_cpu, PcStatusFormat.percent(it)) },
        status.memory?.let {
            stringResource(R.string.pc_say_ram, PcStatusFormat.memoryGb(it.usedBytes, locale), PcStatusFormat.memoryGb(it.totalBytes, locale))
        },
    ).joinToString(", ").replaceFirstChar { it.titlecase(locale) }
    val sentences = listOfNotNull(
        stringResource(R.string.pc_say_title),
        readings.takeIf { it.isNotEmpty() },
        stringResource(R.string.pc_say_hermes_down).takeIf { status.hermesRunning == false },
        asOf?.let { stringResource(R.string.pc_say_as_of, it).replaceFirstChar { c -> c.titlecase(locale) } },
    )
    return sentences.joinToString(". ", postfix = ".")
}
