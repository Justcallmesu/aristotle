package io.github.justcallmesu.aristotle.ui.chat

import io.github.justcallmesu.aristotle.R
import io.github.justcallmesu.aristotle.data.chat.ChatLoadProblem

/** The words of the chat's load-failed page for one cause: a title, a body (with [profile] when it names one). */
data class LoadFailedCopy(val title: Int, val body: Int, val profile: String? = null) {
    companion object {
        /** [profile]: the chat's profile, when the screen knows it; the profile text says "this chat's profile" without it. */
        fun of(problem: ChatLoadProblem, profile: String?): LoadFailedCopy = when (problem) {
            is ChatLoadProblem.BusyElsewhere -> LoadFailedCopy(R.string.chat_busy_title, R.string.chat_busy_body)
            is ChatLoadProblem.NotFound -> LoadFailedCopy(R.string.chat_notfound_title, R.string.chat_notfound_body)
            is ChatLoadProblem.ProfileUnavailable -> {
                val name = profile?.takeIf { it.isNotBlank() }
                LoadFailedCopy(R.string.chat_profile_title, if (name != null) R.string.chat_profile_body else R.string.chat_profile_body_unnamed, name)
            }
            is ChatLoadProblem.Unknown -> LoadFailedCopy(R.string.chat_load_failed_title, R.string.chat_load_failed_body)
        }
    }
}
