package io.github.justcallmesu.aristotle.ui.pcs

import android.icu.text.RelativeDateTimeFormatter
import android.icu.text.RelativeDateTimeFormatter.AbsoluteUnit
import android.icu.text.RelativeDateTimeFormatter.Direction
import android.icu.text.RelativeDateTimeFormatter.RelativeUnit
import android.icu.util.ULocale
import java.util.Locale

/** How long ago a PC was last used, as a unit and a count (never in the future). */
sealed interface AgoSpan {
    data object Now : AgoSpan
    data class Minutes(val n: Int) : AgoSpan
    data class Hours(val n: Int) : AgoSpan
    data object Yesterday : AgoSpan
    data class Days(val n: Int) : AgoSpan
    data class Weeks(val n: Int) : AgoSpan
    data class Months(val n: Int) : AgoSpan
    data class Years(val n: Int) : AgoSpan
}

/**
 * "last used 2 hours ago" in the app's language. `DateUtils.getRelativeTimeSpanString` reads the system locale (below
 * Android 13) and says "in 2 minutes" when the clock was set back; this clamps to [now] and formats with ICU in [locale].
 */
object RelativeTimes {
    private const val MINUTE = 60_000L
    private const val HOUR = 60 * MINUTE
    private const val DAY = 24 * HOUR

    /** [used] never after [now]: a clock set back reads as "now", not "in 2 minutes". */
    fun clamp(used: Long, now: Long): Long = minOf(used, now)

    fun span(used: Long, now: Long): AgoSpan {
        val ago = now - clamp(used, now)
        return when {
            ago < MINUTE -> AgoSpan.Now
            ago < HOUR -> AgoSpan.Minutes((ago / MINUTE).toInt())
            ago < DAY -> AgoSpan.Hours((ago / HOUR).toInt())
            ago < 2 * DAY -> AgoSpan.Yesterday
            ago < 7 * DAY -> AgoSpan.Days((ago / DAY).toInt())
            ago < 30 * DAY -> AgoSpan.Weeks((ago / (7 * DAY)).toInt())
            ago < 365 * DAY -> AgoSpan.Months((ago / (30 * DAY)).toInt())
            else -> AgoSpan.Years((ago / (365 * DAY)).toInt())
        }
    }

    /** [span] in words, first letter lower case (it follows "last used"). */
    fun ago(used: Long, now: Long, locale: Locale): String {
        val format = RelativeDateTimeFormatter.getInstance(ULocale.forLocale(locale))
        fun past(n: Int, unit: RelativeUnit) = format.format(n.toDouble(), Direction.LAST, unit)
        val text = when (val span = span(used, now)) {
            AgoSpan.Now -> format.format(Direction.PLAIN, AbsoluteUnit.NOW)
            is AgoSpan.Minutes -> past(span.n, RelativeUnit.MINUTES)
            is AgoSpan.Hours -> past(span.n, RelativeUnit.HOURS)
            AgoSpan.Yesterday -> format.format(Direction.LAST, AbsoluteUnit.DAY)
            is AgoSpan.Days -> past(span.n, RelativeUnit.DAYS)
            is AgoSpan.Weeks -> past(span.n, RelativeUnit.WEEKS)
            is AgoSpan.Months -> past(span.n, RelativeUnit.MONTHS)
            is AgoSpan.Years -> past(span.n, RelativeUnit.YEARS)
        }
        return text.replaceFirstChar { it.lowercase(locale) }
    }
}
