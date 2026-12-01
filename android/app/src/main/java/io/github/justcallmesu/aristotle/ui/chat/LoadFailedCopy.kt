package io.github.justcallmesu.aristotle.ui.chat

import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.chat.ChatLoadProblem
import io.github.justcallmesu.aristotle.ui.components.ErrorAction
import io.github.justcallmesu.aristotle.ui.components.LinkPathSpec
import io.github.justcallmesu.aristotle.ui.components.LinkTiles
import io.github.justcallmesu.aristotle.ui.components.PathTile
import io.github.justcallmesu.aristotle.ui.components.RetryCue
import io.github.justcallmesu.aristotle.ui.components.TileState

/**
 * The chat's load-failed page for one cause: a title, a body (with [profile] when it names one), the one [action] and
 * the link strip (Phone / Hermes / Chat).
 */
data class LoadFailedCopy(val title: Int, val body: Int, val action: ErrorAction, val path: LinkPathSpec, val profile: String? = null) {
    companion object {
        /** [profile]: the chat's profile, when the screen knows it; the profile text says "this chat's profile" without it. */
        fun of(problem: ChatLoadProblem, profile: String?): LoadFailedCopy = when (problem) {
            is ChatLoadProblem.BusyElsewhere -> LoadFailedCopy(
                R.string.chat_busy_title,
                R.string.chat_busy_body,
                ErrorAction.RetryNow,
                strip(LinkTiles.hermesAnswered, LinkTiles.chat(R.string.link_busy, TileState.Busy), cutAtChat = true),
            )
            is ChatLoadProblem.NotFound -> LoadFailedCopy(
                R.string.chat_notfound_title,
                R.string.chat_notfound_body,
                ErrorAction.BackToChats,
                strip(LinkTiles.hermesAnswered, LinkTiles.chat(R.string.link_not_found, TileState.Failing)),
            )
            is ChatLoadProblem.ProfileUnavailable -> {
                val name = profile?.takeIf { it.isNotBlank() }
                LoadFailedCopy(
                    R.string.chat_profile_title,
                    if (name != null) R.string.chat_profile_body else R.string.chat_profile_body_unnamed,
                    ErrorAction.Retry,
                    strip(LinkTiles.hermes(R.string.link_profile_not_served, TileState.Failing), LinkTiles.chat(R.string.link_not_reached, TileState.NotReached), cutAtChat = true),
                    name,
                )
            }
            is ChatLoadProblem.Unknown -> LoadFailedCopy(
                R.string.chat_load_failed_title,
                R.string.chat_load_failed_body,
                ErrorAction.Retry,
                strip(LinkTiles.hermesAnswered, LinkTiles.chat(R.string.link_not_loaded, TileState.Failing)),
            )
        }

        /** The retry line: only a chat that is busy elsewhere retries by itself, every [BUSY_SECONDS] s ([retryingIn] left; null while it is not counting). */
        fun cueOf(problem: ChatLoadProblem, retryingIn: Int?): RetryCue =
            if (problem is ChatLoadProblem.BusyElsewhere && retryingIn != null) RetryCue.Countdown(retryingIn, BUSY_SECONDS) else RetryCue.None

        val BUSY_SECONDS: Int = (BusyRetryLogic.INTERVAL_MS / 1000).toInt()

        private fun strip(hermes: PathTile, chat: PathTile, cutAtChat: Boolean = false) =
            LinkPathSpec(listOf(LinkTiles.phoneConnected, hermes, chat), listOf(false, cutAtChat))
    }
}
