package io.github.justcallmesu.aristotle.data.chat

import io.github.justcallmesu.aristotle.data.RpcException

/**
 * Why a chat did not load (`session.resume` refused or failed), keyed on Hermes' refusal reason. Every case keeps
 * the raw technical text in [details] (code and reason or message) for the page's mono line.
 */
sealed interface ChatLoadProblem {
    val details: String

    /** `4001 runtime_coordination_required`: the chat is busy in another Hermes runtime on the PC (the Desktop's own backend). */
    data class BusyElsewhere(override val details: String) : ChatLoadProblem

    /** `4001 not_found`, `4007` or "session not found": the chat is not in that profile (deleted, or moved). */
    data class NotFound(override val details: String) : ChatLoadProblem

    /** `4001 profile_mismatch`: the running Hermes does not serve the chat's profile. */
    data class ProfileUnavailable(override val details: String) : ChatLoadProblem

    /** Anything else (a failed load, a timeout, a reason this app does not know). */
    data class Unknown(override val details: String) : ChatLoadProblem

    companion object {
        const val RUNTIME_COORDINATION_REQUIRED = "runtime_coordination_required"
        const val NOT_FOUND = "not_found"
        const val PROFILE_MISMATCH = "profile_mismatch"
        const val SESSION_NOT_FOUND_CODE = 4007
        const val SESSION_NOT_FOUND_MESSAGE = "session not found"

        /** The cause of a failed `session.resume`. Pure: Hermes' `error.data.reason` first, then the legacy code and message. */
        fun of(e: RpcException): ChatLoadProblem {
            val error = e.error ?: return Unknown(e.message.orEmpty())
            val details = "${error.code} ${error.reason ?: error.message}".trim()
            return when {
                error.reason == RUNTIME_COORDINATION_REQUIRED -> BusyElsewhere(details)
                error.reason == NOT_FOUND -> NotFound(details)
                error.reason == PROFILE_MISMATCH -> ProfileUnavailable(details)
                error.code == SESSION_NOT_FOUND_CODE || error.message.trim().equals(SESSION_NOT_FOUND_MESSAGE, ignoreCase = true) -> NotFound(details)
                else -> Unknown(details)
            }
        }
    }
}
